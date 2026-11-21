import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../shared/ordenacao-tabela';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { CaixaFechado, CaixaResumoPagamento, ComercialService } from '@services/comercial.service';
import { ToastService } from '@services/toast.service';

@Component({
  selector: 'app-caixa-listar',
  standalone: true,
  imports: [CabecalhoOrdenavelComponent, CommonModule, CurrencyPipe, DatePipe, FormsModule, MatButtonModule],
  templateUrl: './listar.component.html',
  styleUrl: './listar.component.css'
})
export class ListarComponent implements OnInit {
  readonly ordenacaoTabela1 = new OrdenacaoTabela();

  ordenarTabela1(itens: ReturnType<typeof this.resumoFechamento>) {
    return this.ordenacaoTabela1.ordenar(itens, {
      forma_pagamento: item => this.formaPagamentoLabel(item.forma_pagamento),
      entregue: item => item.valor_entregue ?? item.valor_recebido,
    });
  }


  private readonly acompanhar = atualizacaoDaTela();
  private readonly comercialService = inject(ComercialService);
  private readonly toastService = inject(ToastService);

  private readonly formasPagamentoPadrao = ['PIX', 'CARTAO_CREDITO', 'CARTAO_DEBITO', 'DINHEIRO', 'BOLETO'];

  public readonly resumoCaixaDia = signal<CaixaResumoPagamento[]>([
    { forma_pagamento: 'PIX', valor_total: 0, valor_recebido: 0 },
    { forma_pagamento: 'CARTAO_CREDITO', valor_total: 0, valor_recebido: 0 },
    { forma_pagamento: 'CARTAO_DEBITO', valor_total: 0, valor_recebido: 0 },
    { forma_pagamento: 'DINHEIRO', valor_total: 0, valor_recebido: 0 },
    { forma_pagamento: 'BOLETO', valor_total: 0, valor_recebido: 0 }
  ]);

  public readonly caixasFechados = signal<CaixaFechado[]>([]);
  public readonly modalFechamentoAberto = signal(false);
  public readonly fechandoCaixa = signal(false);
  public readonly carregandoConferencia = signal(false);
  public readonly resumoFechamento = signal<CaixaResumoPagamento[]>([]);
  public valorConferido = 0;
  public valorEsperadoFechamento = 0;
  public dataReferenciaFechamento: string | null = null;
  public editandoFechamento = false;
  public observacoesFechamento = '';

  public readonly totalCaixaDia = computed(() =>
    this.resumoCaixaDia().reduce((total, item) => total + Number(item.valor_total || 0), 0)
  );

  public readonly totalRecebidoCaixaDia = computed(() =>
    this.resumoCaixaDia().reduce((total, item) => total + Number(item.valor_recebido || 0), 0)
  );

  public quebraCaixa(): number {
    return Number((Number(this.valorConferido || 0) - Number(this.valorEsperadoFechamento || 0)).toFixed(2));
  }

  public readonly hoje = new Date();

  public formaPagamentoLabel(forma: string | null | undefined): string {
    const labels: Record<string, string> = {
      PIX: 'PIX',
      BOLETO: 'Boleto',
      CARTAO: 'Cartao credito',
      CARTAO_CREDITO: 'Cartao credito',
      CARTAO_DEBITO: 'Cartao debito',
      DINHEIRO: 'Dinheiro',
      MULTIPLO: 'Multiplo',
      'NAO INFORMADO': 'Nao informado'
    };
    return labels[(forma || '').toUpperCase()] || forma || '-';
  }

  ngOnInit(): void {
    this.acompanhar(['caixa', 'vendas', 'avulso', 'financeiro'], () => this.carregarResumoCaixaDia(), () => !this.modalFechamentoAberto() && !this.fechandoCaixa());

    this.carregarResumoCaixaDia();
  }

  public abrirModalFechamento(): void {
    if (this.carregandoConferencia() || this.fechandoCaixa()) return;
    this.carregandoConferencia.set(true);
    this.comercialService.buscarResumoCaixaDia().subscribe({
      next: (response) => {
        this.resumoCaixaDia.set(this.normalizarResumo(response.resumo || []));
        this.resumoFechamento.set(this.normalizarResumo(response.resumo || []));
        this.valorEsperadoFechamento = Number(this.totalRecebidoCaixaDia().toFixed(2));
        this.valorConferido = this.valorEsperadoFechamento;
        this.dataReferenciaFechamento = response.data_referencia;
        this.editandoFechamento = false;
        this.observacoesFechamento = '';
        this.carregandoConferencia.set(false);
        this.modalFechamentoAberto.set(true);
      },
      error: () => {
        this.carregandoConferencia.set(false);
        this.toastService.error('Não foi possível atualizar os recebimentos para conferir o caixa.');
      }
    });
  }

  public editarFechamento(caixa: CaixaFechado): void {
    this.resumoFechamento.set(this.normalizarResumo(caixa.itens || []));
    this.valorEsperadoFechamento = Number(caixa.valor_total || 0);
    this.valorConferido = Number(caixa.valor_informado ?? caixa.valor_total ?? 0);
    this.dataReferenciaFechamento = caixa.data_referencia || null;
    this.editandoFechamento = true;
    this.observacoesFechamento = caixa.observacoes || '';
    this.modalFechamentoAberto.set(true);
  }

  public fecharModalFechamento(): void {
    if (this.fechandoCaixa()) {
      return;
    }
    this.modalFechamentoAberto.set(false);
  }

  public confirmarFechamento(): void {
    if (this.fechandoCaixa()) return;
    if (!Number.isFinite(Number(this.valorConferido)) || Number(this.valorConferido || 0) < 0) {
      this.toastService.error('Informe um valor conferido valido.');
      return;
    }

    this.fechandoCaixa.set(true);
    this.comercialService.fecharCaixa({
      data_referencia: this.dataReferenciaFechamento,
      valor_informado: Number(this.valorConferido || 0),
      observacoes: this.observacoesFechamento?.trim() || null
    }).subscribe({
      next: () => {
        this.toastService.success(this.editandoFechamento ? 'Fechamento atualizado com sucesso.' : 'Caixa fechado com sucesso.');
        this.modalFechamentoAberto.set(false);
        this.fechandoCaixa.set(false);
        this.carregarResumoCaixaDia();
      },
      error: () => {
        this.fechandoCaixa.set(false);
        this.toastService.error('Nao foi possivel fechar o caixa.');
      }
    });
  }

  private carregarResumoCaixaDia(): void {
    this.comercialService.buscarResumoCaixaDia().subscribe({
      next: (response) => {
        this.resumoCaixaDia.set(this.normalizarResumo(response.resumo || []));
        this.caixasFechados.set(response.fechamentos || []);
      },
      error: () => {
        this.resumoCaixaDia.set(this.normalizarResumo([]));
        this.caixasFechados.set([]);
        this.toastService.error('Nao foi possivel carregar os valores do caixa do dia.');
      }
    });
  }

  private normalizarResumo(resumo: CaixaResumoPagamento[]): CaixaResumoPagamento[] {
    const mapa = new Map<string, CaixaResumoPagamento>();

    for (const formaPagamento of this.formasPagamentoPadrao) {
      mapa.set(formaPagamento, { forma_pagamento: formaPagamento, valor_total: 0, valor_recebido: 0 });
    }

    for (const item of resumo) {
      const formaPagamentoBruta = (item.forma_pagamento || 'NAO INFORMADO').toUpperCase();
      const formaPagamento = formaPagamentoBruta === 'CARTAO' ? 'CARTAO_CREDITO' : formaPagamentoBruta;
      const atual = mapa.get(formaPagamento) || { forma_pagamento: formaPagamento, valor_total: 0, valor_recebido: 0 };

      mapa.set(formaPagamento, {
        forma_pagamento: formaPagamento,
        valor_total: Number(atual.valor_total || 0) + Number(item.valor_total || 0),
        valor_recebido: Number(atual.valor_recebido || 0) + Number(item.valor_recebido || 0),
        valor_entregue: Number(atual.valor_entregue || 0) + Number(item.valor_entregue ?? item.valor_recebido ?? 0),
        valor_troco: Number(atual.valor_troco || 0) + Number(item.valor_troco || 0)
      });
    }

    return Array.from(mapa.values());
  }
}
