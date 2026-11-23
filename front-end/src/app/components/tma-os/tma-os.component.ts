import { CommonModule } from '@angular/common';
import { HttpClient, HttpContext } from '@angular/common/http';
import { AfterViewInit, Component, DestroyRef, ElementRef, OnDestroy, ViewChild, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { environment } from '@environments/environment';
import Chart from 'chart.js/auto';
import { PRESERVAR_SESSAO_NA_FALHA } from 'app/interceptors/auth.interceptor';

interface TmaDia {
  dia: string;
  media_segundos: number | null;
  total: number;
}

@Component({
  selector: 'app-tma-os',
  standalone: true,
  imports: [CommonModule],
  template: `
    <section class="card p-3 mb-3" aria-label="TMA das ordens de servi&ccedil;o">
      <h2 class="h5">Tempo m&eacute;dio das OS &middot; &uacute;ltimos 30 dias</h2>
      <p *ngIf="mensagem" role="status">{{ mensagem }}</p>
      <div [hidden]="!!mensagem" style="height: 17rem">
        <canvas #grafico role="img" aria-label="Tempo m&eacute;dio di&aacute;rio de OS finalizadas ou conclu&iacute;das, em horas"></canvas>
      </div>
    </section>
  `
})
export class TmaOsComponent implements AfterViewInit, OnDestroy {
  @ViewChild('grafico', { static: true }) private grafico!: ElementRef<HTMLCanvasElement>;

  private readonly http = inject(HttpClient);
  private readonly destroyRef = inject(DestroyRef);
  private chart?: Chart<'line', (number | null)[], string>;
  mensagem = 'Carregando TMA...';

  ngAfterViewInit(): void {
    this.http.get<TmaDia[]>(`${environment.apiUrl}/dashboard/tma-os`, {
      withCredentials: true,
      context: new HttpContext().set(PRESERVAR_SESSAO_NA_FALHA, true)
    })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: dias => {
          if (!dias.some(dia => dia.total)) {
            this.mensagem = 'Nenhuma OS finalizada no per\u00edodo.';
            return;
          }
          this.mensagem = '';
          this.chart = new Chart(this.grafico.nativeElement, {
            type: 'line',
            data: {
              labels: dias.map(dia => `${dia.dia.slice(8, 10)}/${dia.dia.slice(5, 7)}`),
              datasets: [{
                label: 'TMA (horas)',
                data: dias.map(dia => dia.media_segundos === null ? null : dia.media_segundos / 3600),
                borderColor: '#2563eb',
                backgroundColor: '#2563eb',
                spanGaps: true
              }]
            },
            options: {
              responsive: true,
              maintainAspectRatio: false,
              scales: { y: { beginAtZero: true, title: { display: true, text: 'Horas' } } },
              plugins: {
                legend: { display: false },
                tooltip: { callbacks: {
                  label: contexto => {
                    const dia = dias[contexto.dataIndex];
                    const horas = (contexto.parsed.y ?? 0).toLocaleString('pt-BR', { maximumFractionDigits: 2 });
                    return `${horas} h (${dia.total} OS)`;
                  }
                } }
              }
            }
          });
        },
        error: () => { this.mensagem = 'N\u00e3o foi poss\u00edvel carregar o TMA.'; }
      });
  }

  ngOnDestroy(): void {
    this.chart?.destroy();
  }
}
