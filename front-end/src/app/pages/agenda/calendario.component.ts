import { Component, computed, input, signal, viewChild } from '@angular/core';
import { FullCalendarComponent, FullCalendarModule } from '@fullcalendar/angular';
import { CalendarOptions, EventApi } from '@fullcalendar/core';
import ptBrLocale from '@fullcalendar/core/locales/pt-br';
import dayGridPlugin from '@fullcalendar/daygrid';
import listPlugin from '@fullcalendar/list';
import timeGridPlugin from '@fullcalendar/timegrid';

@Component({
  selector: 'app-calendario',
  imports: [FullCalendarModule],
  template: `
    <label class="navegacao-data">
      <span>Ir para a data</span>
      <input #data type="date" [value]="dataSelecionada()" (change)="irParaData(data.value)">
    </label>
    <full-calendar [options]="configuracao()"></full-calendar>
  `,
  styleUrl: './calendario.component.css'
})
export class CalendarioComponent {
  public readonly opcoes = input.required<CalendarOptions>();
  public readonly dataSelecionada = signal('');
  private readonly calendario = viewChild.required(FullCalendarComponent);

  public readonly configuracao = computed<CalendarOptions>(() => ({
    plugins: [dayGridPlugin, timeGridPlugin, listPlugin],
    initialView: 'dayGridMonth',
    locale: ptBrLocale,
    firstDay: 1,
    height: 'auto',
    fixedWeekCount: false,
    slotEventOverlap: false,
    views: {
      dayGridMonth: { dayMaxEvents: false, eventOrderStrict: true, firstDay: 0 },
      timeGridWeek: { dayMaxEventRows: 4 },
      timeGridDay: { dayMaxEventRows: false }
    },
    headerToolbar: {
      left: 'prev,next today',
      center: 'title',
      right: 'timeGridDay,timeGridWeek,dayGridMonth,listMonth'
    },
    buttonText: { today: 'Hoje', day: 'Dia', week: 'Semana', month: 'Mês', list: 'Lista' },
    noEventsContent: 'Nenhum compromisso disponível.',
    moreLinkContent: ({ num }) => `Mais ${num}`,
    moreLinkClick: 'timeGridDay',
    eventDidMount: ({ el, event }) => this.atualizarTooltip(el, event),
    eventMouseEnter: ({ el, event }) => this.atualizarTooltip(el, event),
    datesSet: ({ view }) =>
      queueMicrotask(() => this.dataSelecionada.set(view.calendar.formatIso(view.calendar.getDate(), true))),
    ...this.opcoes()
  }));

  private atualizarTooltip(elemento: HTMLElement, evento: EventApi): void {
    if (!evento.start) {
      return;
    }

    const formatador = new Intl.DateTimeFormat('pt-BR', evento.allDay
      ? { dateStyle: 'short', timeZone: 'UTC' }
      : { dateStyle: 'short', timeStyle: 'short' });
    const inicio = evento.allDay ? new Date(evento.startStr) : evento.start;
    let fim = evento.end;
    if (evento.allDay) {
      // O fim de um evento de dia inteiro aponta para o primeiro dia fora da faixa.
      fim = evento.endStr ? new Date(evento.endStr) : inicio;
      if (evento.endStr) {
        fim.setUTCDate(fim.getUTCDate() - 1);
      }
    }

    elemento.title = [
      evento.title,
      'Início: ' + formatador.format(inicio),
      'Fim: ' + (fim ? formatador.format(fim) : 'Sem horário de fim')
    ].join('\n');
  }

  public irParaData(data: string): void {
    if (data) {
      this.calendario().getApi().gotoDate(data);
    }
  }
}
