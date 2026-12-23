import { Component, ElementRef, inject, input } from '@angular/core';

type Valor = string | number | boolean | null | undefined;
const collator = new Intl.Collator('pt-BR', { numeric: true, sensitivity: 'base' });

export class OrdenacaoTabela {
  coluna = '';
  crescente = true;

  constructor(private readonly recarregar?: () => void) {}

  // Nas listas paginadas, a API ordena o conjunto filtrado antes de aplicar o limite.
  get parametros(): [] | [string] {
    return this.coluna ? [(this.crescente ? '' : '-') + this.coluna] : [];
  }

  alternar(coluna: string): void {
    this.crescente = this.coluna !== coluna || !this.crescente;
    this.coluna = coluna;
    this.recarregar?.();
  }

  ordenar<T>(itens: readonly T[] | null | undefined, valores: Record<string, (item: T) => Valor> = {}): readonly T[] {
    if (this.recarregar || !itens || !this.coluna) return itens ?? [];

    const valor = valores[this.coluna] ?? ((item: T) => this.valorPorCaminho(item));
    const sentido = this.crescente ? 1 : -1;
    return itens.map(item => ({ item, valor: valor(item) })).sort((a, b) => {
      if (a.valor == null || a.valor === '') return b.valor == null || b.valor === '' ? 0 : 1;
      if (b.valor == null || b.valor === '') return -1;
      if (typeof a.valor === 'number' && typeof b.valor === 'number') return sentido * (a.valor - b.valor);
      return sentido * collator.compare(String(a.valor), String(b.valor));
    }).map(({ item }) => item);
  }

  private valorPorCaminho(item: unknown): Valor {
    let valor = item;
    for (const campo of this.coluna.split('.')) {
      valor = valor == null ? undefined : (valor as Record<string, unknown>)[campo];
    }
    return valor as Valor;
  }
}

@Component({
  selector: 'th[ordenarPor], span[ordenarPor]',
  template: `
    <button type="button" (click)="ordenacao().alternar(ordenarPor())">
      <span><ng-content /></span>
      <span class="setas" aria-hidden="true">
        <span [class.ativa]="ativa() && ordenacao().crescente">▲</span>
        <span [class.ativa]="ativa() && !ordenacao().crescente">▼</span>
      </span>
      @if (!cabecalhoDeTabela && ativa()) {
        <span class="visually-hidden">{{ ordenacao().crescente ? 'Ordem crescente' : 'Ordem decrescente' }}</span>
      }
    </button>
  `,
  host: {
    '[attr.aria-sort]': 'cabecalhoDeTabela && ativa() ? (ordenacao().crescente ? "ascending" : "descending") : null',
  },
  styles: `
    button {
      display: inline-flex;
      align-items: center;
      gap: .35rem;
      padding: 0;
      border: 0;
      background: transparent;
      color: inherit;
      font: inherit;
      text-align: inherit;
    }
    .setas { display: grid; font-size: .55rem; line-height: .8; }
    .setas span { opacity: .45; }
    .setas .ativa { opacity: 1; }
    button:hover .setas span, button:focus-visible .setas span { opacity: 1; }
  `,
})
export class CabecalhoOrdenavelComponent {
  readonly cabecalhoDeTabela = inject(ElementRef<HTMLElement>).nativeElement.tagName === 'TH';
  readonly ordenarPor = input.required<string>();
  readonly ordenacao = input.required<OrdenacaoTabela>();

  ativa(): boolean {
    return this.ordenacao().coluna === this.ordenarPor();
  }
}

