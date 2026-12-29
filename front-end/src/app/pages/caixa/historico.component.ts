import { CodigoInternoPipe } from '@utils/codigo';
import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ComercialService } from '@services/comercial.service';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { catchError, map, of, startWith, Subject, switchMap } from 'rxjs';

@Component({
  standalone: true,
  imports: [CodigoInternoPipe, CommonModule, RouterLink],
  templateUrl: './historico.component.html',
  styleUrls: ['./listar/listar.component.css', './historico.component.css']
})
export class HistoricoComponent {
  private readonly router = inject(Router);
  private readonly service = inject(ComercialService);
  private readonly atualizar = new Subject<void>();
  private readonly calendario = new Intl.DateTimeFormat('sv-SE', { timeZone: 'America/Sao_Paulo' });
  get hoje() { return this.calendario.format(new Date()); }

  readonly pagamentos: Record<string, string> = {
    CARTAO: 'Crédito', CARTAO_CREDITO: 'Crédito', CARTAO_DEBITO: 'Débito',
    DINHEIRO: 'Dinheiro', MULTIPLO: 'Múltiplo', PIX: 'Pix', BOLETO: 'Boleto'
  };

  readonly consulta = inject(ActivatedRoute).queryParamMap.pipe(
    switchMap(params => this.atualizar.pipe(
      startWith(undefined),
      switchMap(() => {
        const dia = params.get('dia') || this.hoje;
        return this.service.historicoCaixa(dia).pipe(
          map(dados => ({ dia, dados, erro: false })),
          catchError(() => of({ dia, dados: null, erro: true })),
          startWith({ dia, dados: null, erro: false })
        );
      })
    ))
  );

  constructor() {
    atualizacaoDaTela()(['caixa', 'vendas', 'avulso'], () => this.atualizar.next());
  }

  selecionar(dia: string) {
    if (dia && dia <= this.hoje) this.router.navigate(['/caixa/historico'], { queryParams: { dia } });
    else this.atualizar.next();
  }
}
