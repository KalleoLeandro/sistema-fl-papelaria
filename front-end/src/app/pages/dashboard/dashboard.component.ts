import { TmaOsComponent } from '@components/tma-os/tma-os.component';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { Router } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { CalendarOptions, EventInput } from '@fullcalendar/core';
import dayGridPlugin from '@fullcalendar/daygrid';
import listPlugin from '@fullcalendar/list';
import ptBrLocale from '@fullcalendar/core/locales/pt-br';
import { FullCalendarModule } from '@fullcalendar/angular';
import { ContratoCalendario } from '@models/contrato-calendario';
import { DashboardService } from '@services/dashboard.service';
import { LoginService } from '@services/login.service';
import { dataFinanceiro } from '@models/financeiro';
import Chart from 'chart.js/auto';
import { Subscription } from 'rxjs';

@Component({
  selector: 'app-dashboard',
  imports: [TmaOsComponent, CommonModule, MatCardModule, FullCalendarModule],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css'
})
export class DashboardComponent implements OnInit, OnDestroy {
  private readonly acompanhar = atualizacaoDaTela();
  private dashboardService = inject(DashboardService);
  private loginService = inject(LoginService);
  private router = inject(Router);

  public perfil = sessionStorage.getItem('perfil') || '';
  public visaoOperacional = false;

  private readonly itensExecutivos = [
    { id: 'lucroMes', nome: 'Faturamento do mês' },
    { id: 'lucroAno', nome: 'Faturamento anual' },
    { id: 'contratosEncerrando', nome: 'Contratos encerrando' },
    { id: 'chamadosCancelados', nome: 'Chamados cancelados' }
  ];
  private readonly itensOperacionais = [
    { id: 'chamadosMes', nome: 'Chamados no mês' },
    { id: 'chamadosAtrasados', nome: 'Chamados em atraso' },
    { id: 'chamadosAtendidos', nome: 'Atendidos por mim' }
  ];

  public get itensDashboard() {
    return [
      ...(this.isAdmin ? this.itensExecutivos : this.itensOperacionais),
      { id: 'tma', nome: 'Tempo médio das OS' },
      { id: 'graficoPrincipal', nome: this.isAdmin ? 'Faturamento por mês' : 'Chamados por mês' },
      { id: 'atendimentosTipo', nome: 'Atendimentos por tipo' },
      { id: 'vendas', nome: 'Vendas por mês' },
      ...(this.isAdmin ? [{ id: 'faturamentoPeriodo', nome: 'Faturamento por período' }] : []),
      ...(this.isAdmin ? [{ id: 'calendario', nome: 'Calendário de contratos' }] : [])
    ];
  }

  private readonly ocultosPorPadrao = ['faturamentoPeriodo'];

  public itemVisivel(id: string): boolean {
    const preferencia = localStorage.getItem(this.chavePreferencia(id));
    return this.ocultosPorPadrao.includes(id) ? preferencia === 'visivel' : preferencia !== 'oculto';
  }

  public alterarVisibilidade(id: string, visivel: boolean): void {
    const chave = this.chavePreferencia(id);
    if (visivel !== this.ocultosPorPadrao.includes(id)) {
      localStorage.removeItem(chave);
    } else {
      localStorage.setItem(chave, visivel ? 'visivel' : 'oculto');
    }

    if (id === 'faturamentoPeriodo') {
      this.carregarFaturamentoPeriodo();
    }
  }

  private chavePreferencia(id: string): string {
    const usuario = sessionStorage.getItem('userName') || this.perfil;
    return JSON.stringify(['dashboard', usuario, this.isAdmin ? 'executivo' : 'operacional', id]);
  }

  public alternarVisao(operacional: boolean): void {
    if (this.perfil !== 'ADMIN' || this.visaoOperacional === operacional) {
      return;
    }
    this.visaoOperacional = operacional;
    this.areaChart?.destroy();
    this.tipoChart?.destroy();
    this.areaChart = null;
    this.tipoChart = null;
    this.limparFaturamentoPeriodo();
    this.carregarDashboard();
  }

  public lucroMes = 0;
  public lucroAno = 0;
  public contratosEncerrando = 0;
  public chamadosCancelados = 0;

  public chamadosMes = 0;
  public chamadosAtrasados = 0;
  public chamadosAtendidosPorMim = 0;
  public contratosCalendario: ContratoCalendario[] = [];

  public calendarioContratosOptions: CalendarOptions = {
    plugins: [dayGridPlugin, listPlugin],
    initialView: 'dayGridMonth',
    locale: ptBrLocale,
    firstDay: 1,
    height: 'auto',
    dayMaxEventRows: 3,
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
    noEventsContent: 'Nenhum contrato com data final cadastrada.',
    events: [],
    eventClick: ({ event }) => {
      const idEmpresa = Number(event.extendedProps['idEmpresa']);

      if (idEmpresa) {
        this.router.navigate(['/empresas/detalhes', idEmpresa]);
      }
    }
  };

  private areaChart: Chart | null = null;
  private tipoChart: Chart | null = null;
  private vendasChart: Chart | null = null;
  private periodoChart: Chart | null = null;
  private consultaPeriodo?: Subscription;

  public periodo = this.periodoPadrao();
  public totalPeriodo = 0;
  public erroPeriodo = '';
  public carregandoPeriodo = false;

  public ngOnInit(): void {
    this.acompanhar([], () => this.carregarDashboard());

    this.loginService.getPerfil().subscribe({
      next: (response) => {
        this.perfil = response.role || this.perfil;
        this.loginService.persistSessionMetadata(response);
        this.carregarDashboard();
      },
      error: (error) => {
        console.log(error);
        this.carregarDashboard();
      }
    });
  }

  public ngOnDestroy(): void {
    this.areaChart?.destroy();
    this.tipoChart?.destroy();
    this.vendasChart?.destroy();
    this.limparFaturamentoPeriodo();
  }

  public get isAdmin(): boolean {
    return this.perfil === 'ADMIN' && !this.visaoOperacional;
  }

  public get dashboardDescricao(): string {
    return this.isAdmin
      ? 'Resumo operacional do mês, contratos ativos e indicadores financeiros.'
      : 'Resumo operacional do mês com foco na sua execução e acompanhamento dos chamados.';
  }

  public get contratosProximosVencimentos(): ContratoCalendario[] {
    return this.contratosCalendario.filter((contrato) =>
      contrato.diasParaEncerrar >= 0 && contrato.diasParaEncerrar < 30
    );
  }

  private carregarDashboard(): void {
    this.carregarGraficoPrincipal();
    this.carregarGraficoTipoAtendimento();
    this.carregarGraficoVendasPorMes();

    if (this.isAdmin) {
      this.carregarMetricasAdmin();
      return;
    }

    this.carregarMetricasUsuario();
  }

  private carregarMetricasAdmin(): void {
    this.carregarFaturamentoPeriodo();

    this.dashboardService.retornarLucrosDoMes().subscribe({
      next: (response) => {
        this.lucroMes = response.lucro || 0;
      },
      error: (error: any) => console.log(error)
    });

    this.dashboardService.retornarLucrosDoAno().subscribe({
      next: (response) => {
        this.lucroAno = response.lucro || 0;
      },
      error: (error: any) => console.log(error)
    });

    this.dashboardService.retornarContratosAcabando().subscribe({
      next: (response) => {
        this.contratosEncerrando = response.total || 0;
      },
      error: (error: any) => console.log(error)
    });

    this.dashboardService.retornarContratosCalendario().subscribe({
      next: (response: ContratoCalendario[]) => {
        this.contratosCalendario = response || [];
        this.atualizarEventosCalendario();
      },
      error: (error: any) => console.log(error)
    });

    this.dashboardService.retornarChamadosCancelados().subscribe({
      next: (response) => {
        this.chamadosCancelados = response.total || 0;
      },
      error: (error: any) => console.log(error)
    });
  }

  private carregarMetricasUsuario(): void {
    this.dashboardService.retornarTotalChamadosMes().subscribe({
      next: (response) => {
        this.chamadosMes = response.total || 0;
      },
      error: (error: any) => console.log(error)
    });

    this.dashboardService.retornarChamadosAtrasados().subscribe({
      next: (response) => {
        this.chamadosAtrasados = response.total || 0;
      },
      error: (error: any) => console.log(error)
    });

    this.dashboardService.retornarChamadosAtendidosPorMim().subscribe({
      next: (response) => {
        this.chamadosAtendidosPorMim = response.total || 0;
      },
      error: (error: any) => console.log(error)
    });
  }

  private carregarGraficoPrincipal(): void {
    const operacional = !this.isAdmin;
    this.dashboardService.retornarLucrosPorMes(undefined, operacional).subscribe({
      next: (response) => {
        if (operacional === this.isAdmin) return;
        const labels = response.map((item: { mes: string }) => item.mes);
        const valores = response.map((item: { valor: number }) => item.valor);
        this.renderAreaChart(labels, valores);
      },
      error: (error: any) => console.log(error)
    });
  }

  private carregarGraficoTipoAtendimento(): void {
    const operacional = !this.isAdmin;
    this.dashboardService.retornarQuantidadeAtendimentosPorTipo(undefined, operacional).subscribe({
      next: (response) => {
        if (operacional === this.isAdmin) return;
        const labels = response.map((item: { tipo: string | null }) => {
          const tipo = item.tipo?.trim();
          return tipo ? tipo : 'Sem definição';
        });
        const valores = response.map((item: { quantidade: number }) => item.quantidade);
        this.renderTipoChart(labels, valores);
      },
      error: (error: any) => console.log(error)
    });
  }

  private carregarGraficoVendasPorMes(): void {
    this.dashboardService.retornarVendasPorMes().subscribe({
      next: (response) => {
        const labels = response.map((item: { mes: string }) => item.mes);
        const valores = response.map((item: { valor: number }) => item.valor);
        this.renderVendasChart(labels, valores);
      },
      error: (error: any) => console.log(error)
    });
  }

  private periodoPadrao(): { inicio: string; fim: string } {
    const hoje = new Date();
    return {
      inicio: dataFinanceiro(new Date(hoje.getFullYear(), hoje.getMonth(), 1)),
      fim: dataFinanceiro(hoje)
    };
  }

  public pesquisarPeriodo(inicio: string, fim: string): void {
    if (!inicio || !fim || fim < inicio) {
      this.limparFaturamentoPeriodo();
      this.erroPeriodo = 'Informe uma data final igual ou posterior à inicial.';
      return;
    }
    this.periodo = { inicio, fim };
    this.carregarFaturamentoPeriodo();
  }

  private limparFaturamentoPeriodo(): void {
    this.consultaPeriodo?.unsubscribe();
    this.periodoChart?.destroy();
    this.periodoChart = null;
    this.totalPeriodo = 0;
    this.erroPeriodo = '';
    this.carregandoPeriodo = false;
  }

  /** Consulta somente quando o item esta ativado na visao executiva. */
  private carregarFaturamentoPeriodo(): void {
    if (!this.isAdmin || !this.itemVisivel('faturamentoPeriodo')) {
      this.limparFaturamentoPeriodo();
      return;
    }

    this.consultaPeriodo?.unsubscribe();
    this.carregandoPeriodo = true;
    this.erroPeriodo = '';
    this.consultaPeriodo = this.dashboardService
      .retornarFaturamentoPorPeriodo(this.periodo.inicio, this.periodo.fim)
      .subscribe({
        next: (serie) => {
          this.carregandoPeriodo = false;
          this.totalPeriodo = serie.reduce((total, item) => total + item.valor, 0);
          this.renderPeriodoChart(
            serie.map((item) => item.mes.split('-').reverse().join('/')),
            serie.map((item) => item.valor)
          );
        },
        error: () => {
          this.limparFaturamentoPeriodo();
          this.erroPeriodo = 'Não foi possível consultar o período. Use um intervalo de até 10 anos e tente novamente.';
        }
      });
  }

  private renderPeriodoChart(labels: string[], valores: number[]): void {
    const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
    this.periodoChart?.destroy();
    this.periodoChart = new Chart('faturamento-periodo', {
      type: 'bar',
      data: {
        labels,
        datasets: [{
          label: 'Faturamento',
          data: valores,
          backgroundColor: '#0067c4',
          borderRadius: 4,
          maxBarThickness: 40
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { display: false },
          tooltip: { callbacks: { label: (item) => moeda.format(Number(item.raw)) } }
        },
        scales: {
          x: { grid: { display: false } },
          y: { beginAtZero: true, ticks: { callback: (valor) => moeda.format(Number(valor)) } }
        }
      }
    });
  }

  private renderAreaChart(labels: string[], valores: number[]): void {
    this.areaChart?.destroy();
    this.areaChart = new Chart('area', {
      type: 'bar',
      data: {
        labels,
        datasets: [{
          label: this.isAdmin ? 'Valores por mês' : 'Chamados por mês',
          data: valores,
          backgroundColor: [
            'rgba(59, 130, 246, 0.25)',
            'rgba(16, 185, 129, 0.25)',
            'rgba(244, 114, 182, 0.25)',
            'rgba(245, 158, 11, 0.25)',
            'rgba(14, 165, 233, 0.25)',
            'rgba(99, 102, 241, 0.25)',
            'rgba(34, 197, 94, 0.25)',
            'rgba(239, 68, 68, 0.25)',
            'rgba(168, 85, 247, 0.25)',
            'rgba(20, 184, 166, 0.25)',
            'rgba(251, 146, 60, 0.25)',
            'rgba(100, 116, 139, 0.25)'
          ],
          borderColor: [
            'rgb(59, 130, 246)',
            'rgb(16, 185, 129)',
            'rgb(244, 114, 182)',
            'rgb(245, 158, 11)',
            'rgb(14, 165, 233)',
            'rgb(99, 102, 241)',
            'rgb(34, 197, 94)',
            'rgb(239, 68, 68)',
            'rgb(168, 85, 247)',
            'rgb(20, 184, 166)',
            'rgb(251, 146, 60)',
            'rgb(100, 116, 139)'
          ],
          borderWidth: 1,
          borderRadius: 14
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false
      }
    });
  }

  private renderTipoChart(labels: string[], valores: number[]): void {
    this.tipoChart?.destroy();
    this.tipoChart = new Chart('tipo-atendimento', {
      type: 'doughnut',
      data: {
        labels,
        datasets: [{
          data: valores,
          backgroundColor: ['#0f172a', '#0067c4', '#2563eb', '#ef4444'],
          borderColor: '#ffffff',
          borderWidth: 3,
          hoverOffset: 8
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: {
            position: 'bottom'
          }
        }
      }
    });
  }

  private renderVendasChart(labels: string[], valores: number[]): void {
    this.vendasChart?.destroy();
    this.vendasChart = new Chart('vendas-por-mes', {
      type: 'line',
      data: {
        labels,
        datasets: [{
          label: 'Faturamento de vendas',
          data: valores,
          borderColor: '#0067c4',
          backgroundColor: 'rgba(0, 103, 196, 0.18)',
          fill: true,
          tension: 0.35,
          borderWidth: 3,
          pointRadius: 4,
          pointHoverRadius: 6,
          pointBackgroundColor: '#0067c4'
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: {
            display: false
          }
        }
      }
    });
  }

  public navegarParaEmpresa(idEmpresa: number): void {
    this.router.navigate(['/empresas/detalhes', idEmpresa]);
  }

  public formatarDataContrato(dataFim: string): string {
    if (!dataFim) {
      return '-';
    }

    return new Intl.DateTimeFormat('pt-BR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric'
    }).format(new Date(dataFim));
  }

  public descricaoDiasRestantes(diasParaEncerrar: number): string {
    if (diasParaEncerrar < 0) {
      const diasVencidos = Math.abs(diasParaEncerrar);
      return diasVencidos === 1 ? 'Vencido há 1 dia' : `Vencido há ${diasVencidos} dias`;
    }

    if (diasParaEncerrar === 0) {
      return 'Encerra hoje';
    }

    if (diasParaEncerrar === 1) {
      return 'Encerra amanhã';
    }

    return `Encerra em ${diasParaEncerrar} dias`;
  }

  private atualizarEventosCalendario(): void {
    const events: EventInput[] = this.contratosCalendario.map((contrato) => ({
      id: String(contrato.idEmpresa),
      title: contrato.nomeFantasia,
      start: this.normalizarDataCalendario(contrato.dataFim),
      allDay: true,
      backgroundColor: this.resolverCorEventoContrato(contrato.diasParaEncerrar),
      borderColor: this.resolverCorEventoContrato(contrato.diasParaEncerrar),
      textColor: '#0f172a',
      extendedProps: {
        idEmpresa: contrato.idEmpresa,
        razaoSocial: contrato.razaoSocial,
        diasParaEncerrar: contrato.diasParaEncerrar,
        dataFim: contrato.dataFim
      }
    }));

    this.calendarioContratosOptions = {
      ...this.calendarioContratosOptions,
      events
    };
  }

  private normalizarDataCalendario(dataFim: string): string {
    return dataFim ? dataFim.slice(0, 10) : '';
  }

  private resolverCorEventoContrato(diasParaEncerrar: number): string {
    if (diasParaEncerrar < 0) {
      return '#fca5a5';
    }

    if (diasParaEncerrar <= 7) {
      return '#fdba74';
    }

    if (diasParaEncerrar <= 30) {
      return '#fde68a';
    }

    return '#93c5fd';
  }
}
