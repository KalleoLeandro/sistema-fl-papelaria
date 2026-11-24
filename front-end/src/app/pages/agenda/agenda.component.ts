import { agendamentoEmAtraso } from '@utils/agendamento-atraso.util';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, HostListener, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, of, switchMap, timer } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { Router } from '@angular/router';
import { FullCalendarModule } from '@fullcalendar/angular';
import { CalendarOptions, EventInput } from '@fullcalendar/core';
import ptBrLocale from '@fullcalendar/core/locales/pt-br';
import dayGridPlugin from '@fullcalendar/daygrid';
import listPlugin from '@fullcalendar/list';
import { AgendaEvento } from '@models/agenda-evento';
import { CORES_AGENDAMENTO } from '@models/agendamento-cores';
import { DashboardService } from '@services/dashboard.service';
import { AgendamentoService, GoogleCalendarStatus } from '@services/agendamento.service';
import { ToastService } from '@services/toast.service';

@Component({
  selector: 'app-agenda',
  standalone: true,
  imports: [
    CommonModule,
    MatButtonModule,
    MatCardModule,
    FullCalendarModule
  ],
  templateUrl: './agenda.component.html',
  styleUrl: './agenda.component.css'
})
export class AgendaComponent implements OnInit {
  private readonly acompanhar = atualizacaoDaTela();
  private readonly destroyRef = inject(DestroyRef);
  private readonly router = inject(Router);
  private readonly dashboardService = inject(DashboardService);

  private readonly agendamentoService = inject(AgendamentoService);
  private readonly toast = inject(ToastService);
  public google?: GoogleCalendarStatus;
  public autorizandoGoogle = false;
  public readonly podeAutorizarGoogle = ['ADMIN', 'DEV'].includes(sessionStorage.getItem('perfil') ?? '');

  public agendaEventos: AgendaEvento[] = [];
  public calendarioOptions: CalendarOptions = {
    plugins: [dayGridPlugin, listPlugin],
    initialView: 'dayGridMonth',
    locale: ptBrLocale,
    firstDay: 1,
    height: 'auto',
    dayMaxEventRows: 4,
    fixedWeekCount: false,
    headerToolbar: {
      left: 'prev,next today',
      center: 'title',
      right: 'dayGridMonth,listMonth'
    },
    buttonText: {
      today: 'Hoje',
      month: 'Mês',
      list: 'Lista'
    },
    noEventsContent: 'Nenhum compromisso disponível.',
    events: [],
    eventClick: ({ event }) => this.navegarParaDetalhe(event.extendedProps['referenciaId'], event.extendedProps['tipo'])
  };

  public ngOnInit(): void {
    this.acompanhar(['agendamento', 'avulso', 'atendimento', 'portal', 'vendas'], () => this.carregarAgenda());

    this.carregarAgenda();
    timer(0, 15000).pipe(
      switchMap(() => this.agendamentoService.statusGoogle().pipe(catchError(() => of(undefined)))),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(status => this.google = status);
  }

  public abrirCadastroAgendamento(): void {
    this.router.navigate(['/agenda/cadastrar']);
  }

  public navegarParaDetalhe(id: number, tipo: string): void {
    const rota = tipo === 'ORDEM_SERVICO' ? '/ordens-servico/detalhes' : '/agenda/detalhes';
    this.router.navigate([rota, id]);
  }

  public formatarDataEvento(dataEvento: string): string {
    if (!dataEvento) {
      return '-';
    }

    return new Intl.DateTimeFormat('pt-BR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    }).format(new Date(dataEvento));
  }

  public classesStatusEvento(evento: AgendaEvento): string[] {
    return agendamentoEmAtraso(evento.tipo === 'ORDEM_SERVICO' ? evento.dataFim : evento.dataEvento, evento.concluido) ? ['is-overdue'] : [];
  }

  public descricaoStatus(concluido: boolean): string {
    return concluido ? 'Concluído' : 'Não concluído';
  }

  public tituloEvento(evento: AgendaEvento): string {
    return evento.concluido ? `✓ ${evento.titulo}` : evento.titulo;
  }

  public get exibirAutorizacaoGoogle(): boolean {
    return !!this.google?.configurado && this.podeAutorizarGoogle
      && (!this.google.conectado || this.google.requer_autorizacao);
  }

  public conectarGoogle(): void {
    const aba = window.open('about:blank', '_blank');
    if (!aba) {
      this.toast.error('Permita a abertura da aba de autorização no navegador.');
      return;
    }
    aba.opener = null;
    this.autorizandoGoogle = true;
    this.agendamentoService.autorizarGoogle().subscribe({
      next: ({ url }) => {
        this.autorizandoGoogle = false;
        aba.location.replace(url);
      },
      error: () => {
        this.autorizandoGoogle = false;
        aba.close();
        this.toast.error('Não foi possível iniciar a autorização do Google Calendar.');
      }
    });
  }

  @HostListener('window:focus')
  public carregarAgenda(): void {
    this.dashboardService.retornarAgendaEventos().subscribe({
      next: (response: AgendaEvento[]) => {
        this.agendaEventos = (response ?? []).filter(evento => evento.tipo === 'AGENDAMENTO' || evento.tipo === 'ORDEM_SERVICO');
        this.atualizarEventosCalendario();
      },
      error: (error: any) => console.log(error)
    });
  }

  public corEvento(evento: AgendaEvento) {
    return CORES_AGENDAMENTO.find(cor => cor.id === evento.corGoogle);
  }

  private atualizarEventosCalendario(): void {
    const events: EventInput[] = this.agendaEventos.map((evento) => {
      const cor = this.corEvento(evento);
      return {
        id: `${evento.tipo}-${evento.referenciaId}`,
        title: this.tituloEvento(evento),
        start: evento.diaInteiro === false ? evento.dataEvento : this.normalizarDataCalendario(evento.dataEvento),
        end: evento.dataFim ? (evento.diaInteiro ? this.normalizarDataCalendario(evento.dataFim) : evento.dataFim) : undefined,
        allDay: evento.diaInteiro ?? true,
        display: cor ? 'block' : undefined,
        backgroundColor: cor?.fundo ?? 'transparent',
        borderColor: cor?.fundo ?? this.resolverCorEvento(evento.concluido),
        textColor: cor?.texto ?? '#0f172a',
        extendedProps: { referenciaId: evento.referenciaId, tipo: evento.tipo }
      };
    });

    this.calendarioOptions = {
      ...this.calendarioOptions,
      events
    };
  }

  private normalizarDataCalendario(dataEvento: string): string {
    return dataEvento ? dataEvento.slice(0, 10) : '';
  }

  private resolverCorEvento(concluido: boolean): string {
    return concluido ? '#16a34a' : '#d97706';
  }

}
