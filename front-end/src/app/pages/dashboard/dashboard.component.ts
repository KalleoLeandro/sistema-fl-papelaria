import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { DashboardService } from '@services/dashboard.service';
import { LoginService } from '@services/login.service';
import Chart from 'chart.js/auto';

@Component({
  selector: 'app-dashboard',
  imports: [CommonModule, MatCardModule],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css'
})
export class DashboardComponent implements OnInit, OnDestroy {
  private dashboardService = inject(DashboardService);
  private loginService = inject(LoginService);

  public perfil = sessionStorage.getItem('perfil') || '';

  public lucroMes = 0;
  public lucroAno = 0;
  public contratosEncerrando = 0;
  public chamadosCancelados = 0;

  public chamadosMes = 0;
  public chamadosAtrasados = 0;
  public chamadosAtendidosPorMim = 0;

  private areaChart: Chart | null = null;
  private tipoChart: Chart | null = null;

  public ngOnInit(): void {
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
  }

  public get isAdmin(): boolean {
    return this.perfil === 'ADMIN';
  }

  public get dashboardDescricao(): string {
    return this.isAdmin
      ? 'Resumo operacional do mês, contratos ativos e indicadores financeiros.'
      : 'Resumo operacional do mês com foco na sua execução e acompanhamento dos chamados.';
  }

  private carregarDashboard(): void {
    this.carregarGraficoPrincipal();
    this.carregarGraficoTipoAtendimento();

    if (this.isAdmin) {
      this.carregarMetricasAdmin();
      return;
    }

    this.carregarMetricasUsuario();
  }

  private carregarMetricasAdmin(): void {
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
    this.dashboardService.retornarLucrosPorMes().subscribe({
      next: (response) => {
        const labels = response.map((item: { mes: string }) => item.mes);
        const valores = response.map((item: { valor: number }) => item.valor);
        this.renderAreaChart(labels, valores);
      },
      error: (error: any) => console.log(error)
    });
  }

  private carregarGraficoTipoAtendimento(): void {
    this.dashboardService.retornarQuantidadeAtendimentosPorTipo().subscribe({
      next: (response) => {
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
          backgroundColor: ['#0f172a', '#d99e04', '#2563eb', '#ef4444'],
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
}
