import { CodigoInternoPipe } from '@utils/codigo';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../shared/ordenacao-tabela';
import { CommonModule } from '@angular/common';
import { Component, DestroyRef, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { RouterLink } from '@angular/router';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { Produto } from '@models/produto';
import { CompraService } from '@services/compra.service';
import { CadastroXml, ImportacaoXmlService, ItemXml, ProdutoCatalogoXml, PreviaXml, ResultadoXml, TipoImportacaoXml } from '@services/importacao-xml.service';
import { getHttpErrorMessage } from '@utils/http-error.util';

@Component({
  selector: 'app-importar-xml',
  imports: [CodigoInternoPipe, CabecalhoOrdenavelComponent, CommonModule, FormsModule, MatButtonModule, RouterLink, CurrencyMaskModule],
  templateUrl: './importar-xml.component.html',
  styleUrl: './importar-xml.component.css'
})
export class ImportarXmlComponent {
  readonly ordenacaoTabela1 = new OrdenacaoTabela();

  ordenarTabela1(itens: NonNullable<NonNullable<typeof this.previa>['nota']>['itens'], associacoes: NonNullable<typeof this.previa>['associacoes']) {
    const associacao = (item: (typeof itens)[number]) => associacoes[itens.indexOf(item)]?.produto;
    return this.ordenacaoTabela1.ordenar(itens, {
      codigoBarras: item => this.codigosBarras[item.linha] ?? item.codigoBarras,
      valorVenda: item => this.selecionados[item.linha]?.valor_venda ?? associacao(item)?.valorVenda ?? this.valoresVenda[item.linha],
      estoqueMinimo: item => this.selecionados[item.linha]?.estoque_minimo ?? associacao(item)?.estoqueMinimo ?? this.estoquesMinimos[item.linha],
      catalogo: item => this.selecionados[item.linha]?.nome ?? associacao(item)?.nome,
    });
  }


  private readonly importacoes = inject(ImportacaoXmlService);
  private readonly compras = inject(CompraService);
  private readonly destroyRef = inject(DestroyRef);
  private buscaAtual = 0;

  tipo: TipoImportacaoXml = 'COMPRA';
  cadastro: CadastroXml | null = null;
  cadastroGravado = false;
  arquivo: File | null = null;
  previa: PreviaXml | null = null;
  resultado: ResultadoXml | null = null;
  vencimento = '';
  erro = '';
  processando = false;

  buscando = false;
  erroBusca = '';
  linhaBusca: ItemXml | null = null;
  termo = '';
  campo: 'nome' | 'codigo' = 'nome';
  resultados: Produto[] = [];
  selecionados: Record<number, Produto> = {};
  valoresVenda: Record<number, number | null> = {};
  estoquesMinimos: Record<number, number | null> = {};
  codigosBarras: Record<number, string> = {};
  readonly mascaraVenda = { prefix: 'R$ ', thousands: '.', decimal: ',', align: 'left' as const, allowNegative: false };
  readonly mascaraEstoque = { ...this.mascaraVenda, prefix: '', precision: 3 };

  selecionar(evento: Event): void {
    const input = evento.target as HTMLInputElement;
    const arquivo = input.files?.[0] || null;
    input.value = '';
    if (!arquivo || this.processando) return;

    this.limparImportacao();
    this.arquivo = arquivo;
    if (!arquivo.size || arquivo.size > 5 * 1024 * 1024) {
      this.erro = 'Selecione um XML de NF-e de até 5 MB.';
      return;
    }
    this.processando = true;
    if (this.tipo !== 'COMPRA') {
      this.importacoes.previaCadastro(arquivo, this.tipo).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: cadastro => { this.cadastro = cadastro; this.processando = false; },
        error: erro => { this.erro = getHttpErrorMessage(erro, 'Não foi possível ler o cadastro.'); this.processando = false; }
      });
      return;
    }
    this.importacoes.previa(arquivo).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: previa => {
        this.previa = previa;
        this.vencimento = previa.vencimento || '';
        this.processando = false;
      },
      error: erro => {
        this.erro = getHttpErrorMessage(erro, 'Não foi possível ler a NF-e.');
        this.processando = false;
      }
    });
  }

  mudarTipo(tipo: TipoImportacaoXml): void {
    if (this.processando || tipo === this.tipo) return;
    this.tipo = tipo;
    this.limparImportacao();
  }

  private limparImportacao(): void {
    this.arquivo = null;
    this.previa = null;
    this.resultado = null;
    this.cadastro = null;
    this.cadastroGravado = false;
    this.selecionados = {};
    this.valoresVenda = {};
    this.estoquesMinimos = {};
    this.codigosBarras = {};
    this.vencimento = '';
    this.erro = '';
    this.fecharBusca();
  }

  confirmarCadastro(): void {
    if (this.tipo === 'COMPRA' || !this.arquivo || !this.cadastro || this.cadastroGravado || this.processando) return;
    this.processando = true;
    this.erro = '';
    this.importacoes.confirmarCadastro(this.arquivo, this.tipo, this.cadastro.pessoa)
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: cadastro => {
          this.cadastro = cadastro;
          this.cadastroGravado = true;
          this.processando = false;
        },
        error: erro => {
          this.erro = getHttpErrorMessage(erro, 'Não foi possível confirmar o cadastro.');
          this.processando = false;
        }
      });
  }

  buscarPara(item: ItemXml): void {
    this.fecharBusca();
    this.linhaBusca = item;
    this.termo = item.nome.trim().split(/\s+/)[0];
    this.campo = 'nome';
    this.buscarProduto();
  }

  buscarProduto(): void {
    const item = this.linhaBusca;
    if (!item || !this.termo.trim()) return;
    const busca = ++this.buscaAtual;
    this.buscando = true;
    this.erroBusca = '';
    this.resultados = [];
    this.compras.produtos(this.campo, this.termo.trim()).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: produtos => {
        if (busca !== this.buscaAtual) return;
        this.resultados = produtos;
        this.buscando = false;
      },
      error: erro => {
        if (busca !== this.buscaAtual) return;
        this.buscando = false;
        this.erroBusca = getHttpErrorMessage(erro, 'Não foi possível consultar o catálogo.');
      }
    });
  }

  associar(produto: Produto): void {
    const linha = this.linhaBusca;
    if (!linha || !produto.ativo) return;
    for (const item of this.previa?.nota.itens || []) {
      if (!item.codigoBarras && item.codigo === linha.codigo) {
        this.selecionados[item.linha] = produto;
      }
    }
    this.fecharBusca();
  }

  removerAssociacao(codigo: string): void {
    for (const item of this.previa?.nota.itens || []) {
      if (!item.codigoBarras && item.codigo === codigo) delete this.selecionados[item.linha];
    }
  }

  fecharBusca(): void {
    ++this.buscaAtual;
    this.linhaBusca = null;
    this.resultados = [];
    this.buscando = false;
    this.erroBusca = '';
  }

  opcaoSelecionada(associacao: PreviaXml['associacoes'][number]): ProdutoCatalogoXml | null {
    return associacao.opcoes?.find(p => p.codigo === this.selecionados[associacao.linha]?.codigo) ?? null;
  }

  escolherCompartilhado(linha: number, produto: ProdutoCatalogoXml | null): void {
    if (!produto) {
      delete this.selecionados[linha];
      return;
    }
    this.selecionados[linha] = {
      codigo: produto.codigo, nome: produto.nome, ativo: produto.ativo,
      unidade_medida: produto.unidade, valor_venda: produto.valorVenda,
      estoque_atual: produto.estoque, estoque_minimo: produto.estoqueMinimo
    };
  }

  get temConflito(): boolean {
    return this.previa?.associacoes.some(a => !!a.conflito &&
      !a.opcoes?.some(p => p.codigo === this.selecionados[a.linha]?.codigo)) ?? false;
  }

  get temGtinPendente(): boolean {
    return this.previa?.nota.itens.some(item =>
      this.codigosBarras[item.linha] !== undefined
      && this.codigosBarras[item.linha].trim() !== (item.codigoBarras ?? '')) ?? false;
  }

  editarGtin(linha: number, evento: Event): void {
    const input = evento.target as HTMLInputElement;
    const codigo = input.value.replace(/\D/g, '').slice(0, 14);
    if (input.value !== codigo) input.value = codigo;
    this.codigosBarras[linha] = codigo;
  }

  conferirGtin(): void {
    const previa = this.previa;
    if (!this.arquivo || !previa || this.processando || !this.temGtinPendente) return;
    this.processando = true;
    this.erro = '';
    this.fecharBusca();
    this.importacoes.previa(this.arquivo, this.codigosBarras).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: atualizada => {
        previa.associacoes = atualizada.associacoes;
        previa.compraExistente = atualizada.compraExistente;
        for (const [indice, item] of previa.nota.itens.entries()) {
          item.codigoBarras = atualizada.nota.itens[indice].codigoBarras;
          if (this.codigosBarras[item.linha] !== undefined) {
            this.codigosBarras[item.linha] = item.codigoBarras ?? '';
          }
          if (item.codigoBarras) delete this.selecionados[item.linha];
        }
        this.processando = false;
      },
      error: erro => {
        this.erro = getHttpErrorMessage(erro, 'Não foi possível conferir os códigos de barras.');
        this.processando = false;
      }
    });
  }

  confirmar(): void {
    if (this.tipo !== 'COMPRA' || !this.arquivo || !this.previa || !this.vencimento || this.processando || this.previa.compraExistente || this.resultado || this.temConflito || this.temGtinPendente) return;
    this.processando = true;
    this.erro = '';
    this.fecharBusca();
    const ids = Object.fromEntries(Object.entries(this.selecionados).map(([linha, produto]) => [linha, Number(produto.codigo)]));
    const novos = this.previa.nota.itens.filter((item, indice) =>
      !this.previa?.associacoes[indice].produto && !this.selecionados[item.linha]);
    this.importacoes.confirmar(this.arquivo, this.previa.nota.chave, this.vencimento, ids,
      this.previa.nota.fornecedor,
      Object.fromEntries(this.previa.nota.itens.map(item => [item.linha, item.nome])),
      Object.fromEntries(novos.map(item => [item.linha, this.valoresVenda[item.linha] ?? null])),
      this.codigosBarras,
      Object.fromEntries(novos.map(item => [item.linha, this.estoquesMinimos[item.linha] ?? null])))
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: resultado => {
          this.resultado = resultado;
          this.processando = false;
        },
        error: erro => {
          this.erro = getHttpErrorMessage(erro, 'Não foi possível confirmar. Você pode reenviar a mesma NF-e.');
          this.processando = false;
        }
      });
  }
}
