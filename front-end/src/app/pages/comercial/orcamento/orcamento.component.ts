import { ValorReaisDirective } from './valor-reais.directive';
import { CodigoInternoPipe, formatarCodigo } from '@utils/codigo';
import { CadastrarClienteComponent, ClienteCadastrado, DadosNovoCliente } from '../../clientes/cadastrar/cadastrar-cliente.component';
import { MatDialog } from '@angular/material/dialog';
import { CadastroRapidoComponent, CadastroCriado, DadosCadastro } from './cadastro-rapido.component';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../shared/ordenacao-tabela';
import { CommonModule, CurrencyPipe } from '@angular/common';
import { AfterViewInit, Component, DestroyRef, ElementRef, TemplateRef, ViewChild, OnDestroy, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Router } from '@angular/router';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { NgxMaskDirective } from 'ngx-mask';

import { FormSubmitLoaderComponent } from '@components/form-submit-loader/form-submit-loader.component';
import { Cliente, codigoDoCliente } from '@models/cliente';
import { Orcamento, OrcamentoItem } from '@models/orcamento';
import { Produto, produtosPorCodigo } from '@models/produto';
import { ServicoComercial } from '@models/servico-comercial';
import { PagamentoVenda, Venda } from '@models/venda';
import { EmpresasService } from '@services/empresas.service';
import { ComercialService, ComandoVenda, VendaPendente, vendaPodeTerSidoGravada } from '@services/comercial.service';
import { DadosComerciaisPdf, PdfExportService } from '@services/pdf-export.service';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { ProdutoService } from '@services/produto.service';
import { ServicoComercialService } from '@services/servico-comercial.service';
import { ToastService } from '@services/toast.service';
import { UtilsService } from '@services/utils.service';
import { getHttpErrorMessage } from '@utils/http-error.util';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { catchError, firstValueFrom, forkJoin, from, of, throwError } from 'rxjs';

declare const bootstrap: any;

interface ItemEdicao extends OrcamentoItem {
  chave: string;
}

interface CatalogoPesquisaItem {
  tipo_item: 'PRODUTO' | 'SERVICO';
  codigo: string;
  nome: string;
  descricao?: string | null;
  valor: number;
}

interface PagamentoEdicao {
  forma_pagamento: string;
  valor_informado: number;
}

@Component({
  selector: 'app-comercial-orcamento',
  imports: [ValorReaisDirective, CodigoInternoPipe, CabecalhoOrdenavelComponent, CommonModule, FormsModule, CurrencyPipe, CurrencyMaskModule, NgxMaskDirective, MatButtonModule, MatDatepickerModule, MatFormFieldModule, MatInputModule, MatSelectModule, FormSubmitLoaderComponent],
  templateUrl: './orcamento.component.html',
  styleUrl: './orcamento.component.css'
})
export class OrcamentoComponent implements OnInit, AfterViewInit, OnDestroy {
  readonly codigoDoCliente = codigoDoCliente;
  readonly ordenacaoTabela1 = new OrdenacaoTabela();

  ordenarTabela1(itens: typeof this.clientesEncontrados) {
    return this.ordenacaoTabela1.ordenar(itens, {
      id: item => codigoDoCliente(item),
      contato: item => item.celular || item.telefone || item.email,
    });
  }


  private readonly acompanhar = atualizacaoDaTela();
  private readonly cicloDeVida = inject(DestroyRef);
  private chaveSessaoVenda = '';
  public vendaPendente: VendaPendente | null = null;
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly empresasService = inject(EmpresasService);
  private readonly comercialService = inject(ComercialService);
  private readonly pdfExportService = inject(PdfExportService);
  private readonly navigationHistoryService = inject(NavigationHistoryService);
  private readonly dialog = inject(MatDialog);
  private readonly produtoService = inject(ProdutoService);
  private readonly servicoService = inject(ServicoComercialService);
  private readonly toastService = inject(ToastService);
  private readonly utilsService = inject(UtilsService);
  private destroyed = false;
  private catalogoPesquisaTimeout: ReturnType<typeof setTimeout> | null = null;
  private contextoDadosCliente = '';
  private movedModals: Array<{ element: HTMLElement; parent: ParentNode; nextSibling: Node | null }> = [];

  public origemTipo = '';
  public origemId = 0;
  public cadastroOrcamento = false;
  public numeroOsOrcamento: number | null = null;
  public modoPdv = false;
  public modoEdicao = false;
  public somenteLeitura = false;
  public detalheTipo = '';
  public orcamento: Orcamento | null = null;
  public venda: Venda | null = null;
  public produtos: Produto[] = [];
  public servicos: ServicoComercial[] = [];
  public itens: ItemEdicao[] = [];
  @ViewChild('modalCaixaPendente') modalCaixaPendente!: TemplateRef<unknown>;
  @ViewChild('modalPdfVenda') modalPdfVenda!: TemplateRef<unknown>;
  @ViewChild('modalDecisao') modalDecisao!: TemplateRef<unknown>;
  public decisao: 'aprovar' | 'rejeitar' = 'aprovar';
  @ViewChild('modalLimpar') modalLimpar!: TemplateRef<unknown>;
  @ViewChild('modalItem') modalItem!: TemplateRef<unknown>;
  public codigoCliente: number | null = null;
  private nomeClienteAtual = '';
  get clienteNome(): string { return this.nomeClienteAtual; }
  set clienteNome(nome: string) { this.nomeClienteAtual = (nome ?? '').toUpperCase(); }
  public clienteDocumento = '';
  public cep = '';
  public endereco = '';
  public numero: number | null = null;
  public complemento = '';
  public bairro = '';
  public cidade = '';
  public uf = '';
  public telefone = '';
  public celular = '';
  public email = '';
  public contato = '';
  public validadeEm = '';
  public validadeDate: Date | null = null;
  public descontoFinanceiro = 0;
  public acrescimoFinanceiro = 0;
  public observacoes = '';
  public formaPagamento = 'PIX';
  public carregando = false;
  public processando = false;
  public mensagemProcessamento = 'Salvando orcamento...';
  public motivoRejeicao = '';
  public catalogoPesquisa = '';
  public resultadosCatalogo: CatalogoPesquisaItem[] = [];
  public atalhosCatalogo: CatalogoPesquisaItem[] = [];
  public indiceResultadoAtivo = 0;
  public consultandoCliente = false;
  public editandoCliente = false;

  @ViewChild('nomeCliente') campoNomeCliente?: ElementRef<HTMLInputElement>;
  nomeEmEdicao = '';
  documentoEmEdicao = '';
  private consultaCliente?: import('rxjs').Subscription;

  editarCliente(): void {
    if (!this.clienteEditavel || this.processando || this.consultandoCliente) return;
    this.nomeEmEdicao = this.clienteNome;
    this.documentoEmEdicao = this.clienteDocumento;
    this.clientesEncontrados = [];
    this.editandoCliente = true;
    this.abrirModalSelecaoCliente();
    this.campoNomeCliente?.nativeElement.focus();
    requestAnimationFrame(() => {
      if (this.editandoCliente) this.campoNomeCliente?.nativeElement.select();
    });
  }

  cadastrarCliente(): void {
    if (!this.clienteEditavel || this.consultandoCliente || this.processando) return;
    const nome = this.nomeEmEdicao.trim().toUpperCase();
    const documento = this.documentoEmEdicao.replace(/\D/g, '');
    this.fecharModalSelecaoCliente();
    this.dialog.open<CadastrarClienteComponent, DadosNovoCliente, ClienteCadastrado>(CadastrarClienteComponent, {
      width: '1050px', maxWidth: '96vw', maxHeight: '92dvh', ariaLabel: 'Cadastro de cliente',
      data: {
        nome: nome === this.clienteNome.trim() ? '' : nome,
        documento: documento === this.clienteDocumento.replace(/\D/g, '') ? '' : documento
      }
    }).afterClosed().pipe(takeUntilDestroyed(this.cicloDeVida)).subscribe(cadastro => {
      if (!cadastro) {
        this.editandoCliente = true;
        this.abrirModalSelecaoCliente();
        return;
      }
      this.consultandoCliente = true;
      const falha = () => {
        this.consultandoCliente = false;
        this.documentoEmEdicao = cadastro.documento;
        this.editandoCliente = true;
        this.abrirModalSelecaoCliente();
        this.toastService.error('Cliente cadastrado. Busque pelo documento para selecioná-lo.');
      };
      this.consultaCliente = this.comercialService.buscarClientePorDocumento(cadastro.documento, cadastro.tipo)
        .pipe(takeUntilDestroyed(this.cicloDeVida)).subscribe({
          next: cliente => {
            if (!cliente) return falha();
            this.consultandoCliente = false;
            this.preencherClienteEncontrado(cliente, false);
          },
          error: falha
        });
    });
  }

  alterarBuscaCliente(nome = false): void {
    if (nome && this.clienteEncontrado && this.documentoEmEdicao === this.clienteDocumento) {
      this.documentoEmEdicao = '';
    }
    this.clientesEncontrados = [];
  }

  encerrarEdicaoCliente(): void {
    this.consultaCliente?.unsubscribe();
    this.consultandoCliente = false;
    this.editandoCliente = false;
    this.clientesEncontrados = [];
  }

  concluirCliente(): void {
    if (!this.clienteEditavel || this.consultandoCliente || this.clientesEncontrados.length) return;
    this.editandoCliente = false;
    this.clienteNome = this.nomeEmEdicao.trim();
    this.clienteDocumento = this.documentoEmEdicao.trim();
    this.aoAlterarIdentificacaoCliente();
    this.fecharModalSelecaoCliente();
  }

  public clienteEncontrado = false;
  public clientesEncontrados: Cliente[] = [];
  public pagamentosEdicao: PagamentoEdicao[] = [];
  public modalPagamentoVendaAberto = false;
  public exibirObservacoesPagamento = false;
  public readonly formasPagamentoDisponiveis = ['DINHEIRO', 'PIX', 'CARTAO_DEBITO', 'CARTAO_CREDITO', 'BOLETO'];
  public readonly moneyMaskOptions = { prefix: 'R$ ', thousands: '.', decimal: ',', align: 'left', allowNegative: false };

  ngOnInit(): void {
    this.cadastroOrcamento = this.route.snapshot.data['cadastroOrcamento'] === true;
    this.modoPdv = this.route.snapshot.data['modo'] === 'pdv' || this.route.snapshot.routeConfig?.path === 'pdv';
    this.modoEdicao = !!this.route.snapshot.data['edicao'];
    this.somenteLeitura = !!this.route.snapshot.data['readonly'];
    this.detalheTipo = this.route.snapshot.data['detalheTipo'] || '';
    this.origemTipo = (this.route.snapshot.queryParamMap.get('origemTipo') || '').toUpperCase();
    this.origemId = Number(this.route.snapshot.queryParamMap.get('origemId') || '0');
    const orcamentoId = Number(this.route.snapshot.queryParamMap.get('orcamentoId') || '0');
    const vendaId = Number(this.route.snapshot.queryParamMap.get('vendaId') || '0');
    const detalheId = Number(this.route.snapshot.paramMap.get('id') || '0');
    if (this.modoPdv && !this.somenteLeitura) {
      const contexto = this.origemTipo === 'AVULSO' ? 'os:' + this.origemId
        : vendaId || (this.detalheTipo === 'venda' && detalheId) ? 'venda:' + (vendaId || detalheId)
        : orcamentoId ? 'orcamento:' + orcamentoId : 'pdv';
      this.restaurarVendaPendente(contexto);
    }
    this.carregarCatalogo();

    if (this.modoEdicao && detalheId > 0) {
      if (this.detalheTipo === 'venda') {
        this.carregarVendaDetalhe(detalheId);
        return;
      }

      this.carregarOrcamentoPorId(detalheId);
      return;
    }

    if (!this.modoPdv && orcamentoId > 0) {
      this.carregarOrcamentoPorId(orcamentoId);
      return;
    }

    if (this.somenteLeitura && detalheId > 0) {
      if (this.detalheTipo === 'venda') {
        this.acompanhar(['vendas', 'avulso'], () => this.carregarVendaDetalhe(detalheId), () => !this.carregando);
        this.carregarVendaDetalhe(detalheId);
        return;
      }

      this.acompanhar(['orcamentos', 'portal'], () => this.carregarOrcamentoPorId(detalheId), () => !this.carregando);
      this.carregarOrcamentoPorId(detalheId);
      return;
    }

    if (this.modoPdv) {
      if (vendaId > 0) {
        this.carregarVendaDetalhe(vendaId);
        return;
      }

      if (orcamentoId > 0) {
        this.carregarOrcamentoParaVenda(orcamentoId);
        return;
      }

      if(this.origemTipo==='AVULSO' && this.origemId>0){this.inicializarVendaOs();return;}
      this.inicializarNovaVendaPdv();
      return;
    }

    if (this.cadastroOrcamento) {
      if (vendaId > 0) this.carregarCopiaVenda(vendaId);
      return;
    }

    if (!this.origemTipo || !this.origemId) {
      this.router.navigate(['/comercial/orcamentos/listar'], { replaceUrl: true });
      return;
    }

    this.carregarOrcamento();
  }

  public clonarVenda(): void {
    if (!this.venda?.id || this.processando) return;
    this.router.navigate(['/comercial/orcamentos/cadastrar'], { queryParams: { vendaId: this.venda.id } });
  }

  private carregarCopiaVenda(id: number): void {
    this.cadastroOrcamento = false;
    this.carregando = true;
    this.origemTipo = 'LIVRE';
    this.origemId = 0;
    this.comercialService.buscarVendaPorId(id).pipe(takeUntilDestroyed(this.cicloDeVida)).subscribe({
      next: venda => {
        const itens = venda.itens.map(({id, ...item}) => ({ ...item, desconto_definido: true }));
        const descontoItens = itens.reduce((soma, item) => soma + Number(item.valor_desconto || 0), 0);
        this.preencherOrcamento({
          id: 0, origem_tipo: 'LIVRE', status: 'RASCUNHO',
          cliente_nome: venda.cliente_nome, cliente_documento: venda.cliente_documento,
          subtotal: venda.subtotal, total_geral: venda.total_geral,
          total_desconto: venda.total_desconto, total_acrescimo: venda.total_acrescimo,
          desconto_financeiro: Number(Math.max(0, venda.total_desconto - descontoItens).toFixed(2)),
          acrescimo_financeiro: venda.total_acrescimo, observacoes: venda.observacoes, itens
        });
        this.carregando = false;
      },
      error: erro => {
        this.carregando = false;
        this.toastService.error(getHttpErrorMessage(erro, 'Não foi possível copiar a venda.'));
        this.router.navigate(['/comercial/vendas/detalhes', id], { replaceUrl: true });
      }
    });
  }

  public iniciarOrcamento(): void {
    const numeroOs = this.numeroOsOrcamento;
    if (this.processando) {
      return;
    }
    if (numeroOs !== null && (!Number.isInteger(numeroOs) || numeroOs < 1)) {
      this.toastService.warning('Informe um número de OS válido.');
      return;
    }

    this.processando = true;
    this.mensagemProcessamento = 'Abrindo orçamento...';
    const dados = numeroOs === null ? { origem_tipo: 'LIVRE' } : { origem_tipo: 'AVULSO', origem_id: numeroOs };
    this.comercialService.criarOrcamento(dados)
      .pipe(takeUntilDestroyed(this.cicloDeVida))
      .subscribe({
        next: (orcamento) => {
          this.processando = false;
          if (numeroOs === null) {
            this.router.navigate(['/comercial/orcamentos/editar', orcamento.id], { replaceUrl: true });
          } else {
            this.router.navigate(['/comercial/orcamento'], {
              queryParams: { origemTipo: 'AVULSO', origemId: numeroOs, orcamentoId: orcamento.id },
              replaceUrl: true
            });
          }
        },
        error: (erro) => {
          this.processando = false;
          this.toastService.error(getHttpErrorMessage(erro, 'Não foi possível iniciar o orçamento.'));
        }
      });
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    if (this.catalogoPesquisaTimeout) {
      clearTimeout(this.catalogoPesquisaTimeout);
      this.catalogoPesquisaTimeout = null;
    }
    this.fecharModalPagamentoVenda();
    this.encerrarEdicaoCliente();
    this.restaurarModais();
  }

  ngAfterViewInit(): void {
    this.moverModaisParaBody(['modalSelecaoCliente']);
  }

  public removerItem(index: number): void {
    if (this.orcamentoBloqueado || this.somenteLeitura || this.processando) return;
    this.itens.splice(index, 1);
    this.reordenarItens();
  }

  public limparCarrinho(): void {
    if (!this.itens.length || this.orcamentoBloqueado || this.somenteLeitura || this.processando) return;

    this.dialog.open(this.modalLimpar, {
      width: '420px',
      ariaLabelledBy: 'tituloLimpar',
      ariaDescribedBy: 'avisoLimpar',
      autoFocus: '#cancelarLimpeza'
    }).afterClosed().subscribe(confirmado => {
      if (confirmado === true && !this.orcamentoBloqueado && !this.somenteLeitura && !this.processando) {
        this.itens = [];
      }
    });
  }

  cadastrarItem() {
    if (this.orcamentoBloqueado || this.somenteLeitura || this.processando) return;
    this.dialog.open<CadastroRapidoComponent, DadosCadastro, CadastroCriado>(CadastroRapidoComponent, {
      width: '720px', maxWidth: '96vw', data: { pesquisa: this.catalogoPesquisa.trim() }
    }).afterClosed().pipe(takeUntilDestroyed(this.cicloDeVida)).subscribe(item => {
      if (item) this.exibirCadastro(item);
    });
  }

  private exibirCadastro(item: CadastroCriado) {
    if (this.catalogoPesquisaTimeout) clearTimeout(this.catalogoPesquisaTimeout);
    this.catalogoPesquisaTimeout = null;
    const produto = 'valor_venda' in item;
    if (produto) this.produtos.push(item);
    else this.servicos.push(item);
    this.catalogoPesquisa = item.nome;
    this.indiceResultadoAtivo = 0;
    this.resultadosCatalogo = [{
      tipo_item: produto ? 'PRODUTO' : 'SERVICO',
      codigo: item.codigo, nome: item.nome, descricao: item.descricao,
      valor: produto ? item.valor_venda : item.valor_padrao
    }];
  }

  public aoAlterarPesquisa(): void {
    this.indiceResultadoAtivo = 0;
    if (this.catalogoPesquisaTimeout) {
      clearTimeout(this.catalogoPesquisaTimeout);
    }

    this.resultadosCatalogo = [];
    this.catalogoPesquisaTimeout = setTimeout(() => {
      this.catalogoPesquisaTimeout = null;
      this.resultadosCatalogo = this.buscarResultadosCatalogo(this.catalogoPesquisa);
    }, 120);
  }

  public aoTeclaPesquisa(event: KeyboardEvent): void {
    if (this.orcamentoBloqueado || this.somenteLeitura) {
      return;
    }

    if (event.key === 'Enter' && this.catalogoPesquisaTimeout) {
      clearTimeout(this.catalogoPesquisaTimeout);
      this.catalogoPesquisaTimeout = null;
      this.resultadosCatalogo = this.buscarResultadosCatalogo(this.catalogoPesquisa);
    }
    const resultados = this.resultadosCatalogo;
    if (event.key === 'ArrowDown' && resultados.length) {
      event.preventDefault();
      this.indiceResultadoAtivo = Math.min(this.indiceResultadoAtivo + 1, resultados.length - 1);
      return;
    }

    if (event.key === 'ArrowUp' && resultados.length) {
      event.preventDefault();
      this.indiceResultadoAtivo = Math.max(this.indiceResultadoAtivo - 1, 0);
      return;
    }

    if (event.key === 'Enter') {
      event.preventDefault();
      if (this.indiceResultadoAtivo < 0) {
        this.toastService.warning('Código compartilhado. Selecione o produto pelo código interno e pelo preço.');
        return;
      }
      const selecionado = resultados[this.indiceResultadoAtivo];
      if (!selecionado) {
        return;
      }

      this.selecionarResultadoCatalogo(selecionado);
      return;
    }

    if (event.key === 'Escape') {
      this.catalogoPesquisa = '';
      this.indiceResultadoAtivo = 0;
      this.resultadosCatalogo = [];
    }
  }

  public selecionarResultadoCatalogo(item: CatalogoPesquisaItem): void {
    if (this.orcamentoBloqueado || this.somenteLeitura) {
      return;
    }

    const existente = this.itens.find(entry =>
      entry.tipo_item === item.tipo_item &&
      Number(item.tipo_item === 'PRODUTO' ? entry.id_produto : entry.codigo_servico) === Number(item.codigo)
    );
    const novo: ItemEdicao = {
      chave: Date.now() + '-' + Math.random(),
      tipo_item: item.tipo_item,
      id_produto: item.tipo_item === 'PRODUTO' ? Number(item.codigo) : null,
      codigo_servico: item.tipo_item === 'SERVICO' ? Number(item.codigo) : null,
      descricao: item.nome,
      quantidade: 1,
      valor_unitario: existente?.valor_unitario ?? Number(item.valor || 0),
      percentual_desconto: 0,
      valor_desconto: 0,
      valor_total: 0,
      ordem: this.itens.length + 1
    };
    this.abrirItem(novo, false, confirmado => {
      if (existente) {
        existente.quantidade = Number(existente.quantidade) + confirmado.quantidade;
        this.recalcularItem(existente);
      } else {
        this.itens.push(confirmado);
      }
      this.limparPesquisaItem();
    });
  }

  public editarItem(item: ItemEdicao): void {
    this.abrirItem({...item}, true, confirmado => Object.assign(item, confirmado));
  }

  public atualizarDescontoPercentual(item: ItemEdicao): void {
    if (item.percentual_desconto > 0) this.recalcularItem(item);
  }

  public itemValido(item: ItemEdicao): boolean {
    return Number.isSafeInteger(item.quantidade) && item.quantidade > 0 &&
      Number.isFinite(item.valor_unitario) && item.valor_unitario >= 0 &&
      Number(item.valor_desconto ?? 0) >= 0 &&
      Number(item.valor_desconto ?? 0) <= Number((item.quantidade * item.valor_unitario).toFixed(2));
  }

  private abrirItem(item: ItemEdicao, edicao: boolean, aplicar: (item: ItemEdicao) => void): void {
    if (this.orcamentoBloqueado || this.somenteLeitura || this.processando) return;
    this.dialog.open(this.modalItem, {
      width: '420px', data: {item, edicao}, ariaLabelledBy: 'tituloItem', autoFocus: '#quantidadeItem'
    }).afterClosed().subscribe(confirmado => {
      if (!confirmado || !this.itemValido(item) || this.orcamentoBloqueado || this.somenteLeitura || this.processando) return;
      this.recalcularItem(item);
      aplicar(item);
    });
  }

  private limparPesquisaItem(): void {
    this.catalogoPesquisa = '';
    this.indiceResultadoAtivo = 0;
    this.resultadosCatalogo = [];
    this.reordenarItens();
  }

  public resultadoEstaAtivo(index: number): boolean {
    return this.indiceResultadoAtivo === index;
  }

  public tipoCatalogoLabel(tipo: string): string {
    return tipo === 'PRODUTO' ? 'Produto' : 'Servico';
  }

  public formatarCodigoCatalogo(codigo?: string | null): string {
    return formatarCodigo(codigo) || '-';
  }

  public recalcularItem(item: ItemEdicao): void {
    const quantidade = Number(item.quantidade || 0);
    const valorUnitario = Number(item.valor_unitario || 0);
    const percentual = Number(item.percentual_desconto || 0);
    const bruto = Number((quantidade * valorUnitario).toFixed(2));
    item.valor_desconto = percentual > 0
      ? Number(((bruto * percentual) / 100).toFixed(2))
      : Number(Math.max(0, Math.min(bruto, Number(item.valor_desconto || 0))).toFixed(2));
    item.valor_total = Number(Math.max(bruto - Number(item.valor_desconto || 0), 0).toFixed(2));
  }

  public aoAlterarValorDesconto(item: ItemEdicao): void {
    item.desconto_definido = true;
    item.percentual_desconto = 0;
    this.recalcularItem(item);
  }

  public retirarDescontoItem(item: ItemEdicao): void {
    item.valor_desconto = 0;
    this.aoAlterarValorDesconto(item);
  }

  public recalcularResumo(): void {
    this.descontoFinanceiro = Number(this.descontoFinanceiro || 0);
    this.acrescimoFinanceiro = Number(this.acrescimoFinanceiro || 0);
  }

  public buscarCliente(): void {
    const termo = this.documentoEmEdicao.trim() || this.nomeEmEdicao.trim();
    if (!this.clienteEditavel || !termo || this.consultandoCliente) {
      return;
    }

    this.consultandoCliente = true;
    this.consultaCliente = this.comercialService.buscarCliente(termo).subscribe({
      next: (response) => {
        this.consultandoCliente = false;
        if (!response?.length) {
          this.prepararPreenchimentoManualCliente();
          return;
        }

        if (response.length === 1) {
          this.selecionarClienteEncontrado(response[0]);
          return;
        }

        this.clientesEncontrados = response;
      },
      error: (error) => {
        this.consultandoCliente = false;
        if (error?.status === 404 || error?.status === 204) {
          this.prepararPreenchimentoManualCliente();
          return;
        }

        this.toastService.error(getHttpErrorMessage(error, 'Nao foi possivel consultar o cliente.'));
      }
    });
  }

  public buscarCep(): void {
    const cepNormalizado = (this.cep || '').replace(/\D/g, '');
    if (!this.clienteEditavel || cepNormalizado.length !== 8) {
      return;
    }

    this.utilsService.buscarEnderecoPorCep(cepNormalizado).subscribe({
      next: (response) => {
        this.endereco = response?.logradouro || this.endereco;
        this.bairro = response?.bairro || this.bairro;
        this.cidade = response?.localidade || this.cidade;
        this.uf = response?.uf || this.uf;
      },
      error: () => {
        this.toastService.warning('Nao foi possivel localizar o endereco para este CEP.');
      }
    });
  }

  public aoAlterarIdentificacaoCliente(alterouNome = false): void {
    if (this.contextoDadosCliente && this.contextoAtualCliente() !== this.contextoDadosCliente) {
      if (alterouNome && this.clienteEncontrado) this.clienteDocumento = '';
      this.limparDadosComplementaresCliente();
      this.contextoDadosCliente = '';
      this.codigoCliente = null;
      this.clienteEncontrado = false;
    }
  }

  public selecionarClienteEncontrado(cliente: Cliente): void {
    this.preencherClienteEncontrado(cliente);
    this.fecharModalSelecaoCliente();
  }

  public aoAlterarFormaPagamento(): void {
    this.formaPagamento = this.determinarFormaPagamentoPrincipal();
  }

  public formaPagamentoLabel(forma: string | null | undefined): string {
    const labels: Record<string, string> = {
      PIX: 'PIX',
      BOLETO: 'Outros',
      CARTAO: 'Cartão de crédito',
      CARTAO_CREDITO: 'Cartão de crédito',
      CARTAO_DEBITO: 'Cartão de débito',
      DINHEIRO: 'Dinheiro',
      MULTIPLO: 'Multiplo'
    };
    return labels[(forma || '').toUpperCase()] || forma || '-';
  }

  public aoAlterarValorPagamento(): void {
    this.formaPagamento = this.determinarFormaPagamentoPrincipal();
  }

  public onValidadeChange(value: unknown): void {
    this.validadeEm = this.datepickerValueToInputDate(value);
    this.validadeDate = this.inputDateToDate(this.validadeEm);
  }

  public salvarOrcamento(): void {
    if (this.processando) {
      return;
    }

    if (!this.validarValidadeOrcamento()) {
      return;
    }

    if (!this.itens.length) {
      this.toastService.warning('Adicione ao menos um item antes de salvar o orcamento.');
      return;
    }

    this.processando = true;
    this.mensagemProcessamento = this.modoPdv ? 'Salvando venda PDV...' : 'Salvando orcamento...';
    this.persistirOrcamento(() => {
      this.processando = false;
      this.toastService.success(this.modoPdv ? 'PDV atualizado com sucesso.' : 'Orcamento atualizado com sucesso.');
    }, (error) => {
      this.processando = false;
      const message = getHttpErrorMessage(error, 'Nao foi possivel atualizar o orcamento.');
      if (message.toLowerCase().includes('aprovado') || message.toLowerCase().includes('rejeitado')) {
        this.toastService.warning(message);
        this.recarregarContexto();
        return;
      }

      this.toastService.error(message);
    });
  }

  public statusOs: number | null = null;

  public salvarRascunhoOs(abrirPagamento = false): void {
    if (this.processando || this.orcamentoBloqueado || this.origemTipo !== 'AVULSO') return;
    this.registrarVenda({
      tipo: 'rascunho',
      os: this.origemId,
      abrirPagamento,
      dados: { ...this.montarPayloadVenda(), id_ordem_servico: this.origemId, pagamentos: [] }
    });
  }
  public finalizarVenda(): void {
    if (!this.venda || this.processando || this.orcamentoBloqueado) {
      return;
    }

    if(this.origemTipo==='AVULSO'&&(!this.venda.id||this.venda.status==='RASCUNHO')){
      if(this.statusOs!==null&&this.statusOs!==3){this.toastService.warning('Finalize o atendimento da OS antes de receber a venda.');return;}
      this.salvarRascunhoOs(true);return;
    }
    if (this.totalComercialAtual <= 0) {
      this.toastService.warning('Para finalizar uma venda, informe um valor a cobrar.');
      return;
    }
    this.verificarCaixaAntesDoPagamento();
  }

  public confirmarFinalizacaoVenda(): void {
    if (!this.venda || this.processando || this.orcamentoBloqueado) {
      return;
    }

    if (!this.validarPagamentosVenda()) {
      return;
    }

    if (!this.venda.id && (this.venda.id_orcamento || this.orcamento?.id)) {
      this.processando = true;
      this.mensagemProcessamento = 'Atualizando orcamento e finalizando venda...';
      this.persistirOrcamento(() => this.executarAprovacaoOrcamento(), (error) => {
        this.processando = false;
        this.toastService.error(getHttpErrorMessage(error, 'Nao foi possivel atualizar o orcamento antes de finalizar a venda.'));
      });
      return;
    }

    const dados = this.montarPayloadVenda();
    if (this.venda.id > 0 && this.venda.status !== 'RASCUNHO') {
      this.registrarVenda({ tipo: 'editar', dados: { id_venda: this.venda.id, ...dados } });
      return;
    }
    this.registrarVenda({
      tipo: 'criar',
      dados: {
        origem_tipo: this.origemTipo === 'AVULSO' ? 'AVULSO' : this.modoPdv ? 'PDV' : this.venda.origem_tipo || 'LIVRE',
        id_ordem_servico: this.origemTipo === 'AVULSO' ? this.origemId : null,
        ...dados
      }
    });
  }

  public get ehOrcamentoOs(): boolean {
    return this.origemTipo === 'AVULSO' || !!this.orcamento?.id_ordem_servico;
  }

  public confirmarDecisao(acao: 'aprovar' | 'rejeitar'): void {
    if (!this.orcamento || this.processando || this.orcamentoBloqueado || this.ehFluxoVenda) return;
    const id = this.orcamento.id;
    this.decisao = acao;
    this.motivoRejeicao = '';
    this.dialog.open(this.modalDecisao, {
      width: '460px', ariaLabelledBy: 'tituloDecisao', autoFocus: acao === 'rejeitar' ? '#justificativa' : '#cancelarDecisao'
    }).afterClosed().subscribe(confirmado => {
      if (confirmado !== true || this.orcamento?.id !== id || this.orcamentoBloqueado || this.processando) return;
      if (acao === 'aprovar') this.aprovarOrcamento();
      else if (!this.ehOrcamentoOs || this.motivoRejeicao.trim()) this.rejeitarOrcamento();
    });
  }

  private aprovarOrcamento(): void {
    if (!this.orcamento || this.processando) {
      return;
    }

    if (!this.validarValidadeOrcamento()) {
      return;
    }

    if (!this.itens.length) {
      this.toastService.warning('O orcamento precisa ter ao menos um item para ser aprovado.');
      return;
    }

    this.processando = true;
    if (this.ehOrcamentoOs) {
      this.mensagemProcessamento = 'Aprovando orçamento...';
      this.persistirOrcamento(() => {
        this.comercialService.aprovarOrcamentoOs(this.orcamento!.id).subscribe({
          next: orcamento => {
            this.preencherOrcamento(orcamento);
            this.processando = false;
            this.toastService.success('Orçamento aprovado.');
          },
          error: error => {
            this.processando = false;
            this.toastService.error(getHttpErrorMessage(error, 'Não foi possível aprovar o orçamento.'));
          }
        });
      }, error => {
        this.processando = false;
        this.toastService.error(getHttpErrorMessage(error, 'Não foi possível salvar o orçamento.'));
      });
      return;
    }
    this.mensagemProcessamento = 'Preparando venda a partir do orcamento...';
    this.persistirOrcamento(() => {
      const idOrcamento = this.orcamento?.id || 0;
      this.processando = false;
      this.router.navigate(['/comercial/pdv'], {
        queryParams: {
          orcamentoId: idOrcamento,
          origemTipo: this.origemTipo || null,
          origemId: this.origemId || null
        }
      });
    }, (error) => {
      this.processando = false;
      const message = getHttpErrorMessage(error, 'Nao foi possivel preparar a venda a partir do orcamento.');
      this.toastService.error(message);
    });
  }

  private rejeitarOrcamento(): void {
    if (!this.orcamento || this.processando || this.orcamento.status === 'REJEITADO' || this.modoPdv) {
      return;
    }

    this.processando = true;
    this.mensagemProcessamento = 'Rejeitando orcamento...';
    this.comercialService.rejeitarOrcamento({
      id_orcamento: this.orcamento.id,
      motivo: this.motivoRejeicao.trim()
    }).subscribe({
      next: (response) => {
        this.processando = false;
        this.toastService.success(this.ehOrcamentoOs ? 'Orçamento rejeitado e OS finalizada.' : 'Orçamento rejeitado.');
        this.preencherOrcamento(response);
      },
      error: (error) => {
        this.processando = false;
        const message = getHttpErrorMessage(error, 'Nao foi possivel rejeitar o orcamento.');
        if (message.toLowerCase().includes('rejeitad')) {
          this.toastService.info(message);
          this.recarregarContexto();
          return;
        }

        this.toastService.error(message);
      }
    });
  }

  public editarOrcamento(): void {
    if (this.orcamento && !this.ehFluxoVenda) {
      this.router.navigate(['/comercial/orcamentos/editar', this.orcamento.id]);
    }
  }

  public reabrirOrcamento(): void {
    if (!this.orcamento || this.processando || !this.podeReabrirOrcamento) {
      return;
    }

    this.processando = true;
    this.mensagemProcessamento = 'Reabrindo orcamento...';
    this.comercialService.reabrirOrcamento({
      id_orcamento: this.orcamento.id
    }).subscribe({
      next: (response) => {
        this.processando = false;
        this.toastService.success('Orçamento reaberto para edição.');
        if (this.somenteLeitura) return this.editarOrcamento();
        this.preencherOrcamento(response);
      },
      error: (error) => {
        this.processando = false;
        const message = getHttpErrorMessage(error, 'Nao foi possivel reabrir o orcamento.');
        this.toastService.error(message);
      }
    });
  }

  public voltar(): void {
    if (this.somenteLeitura && !this.modoPdv) {
      this.navigationHistoryService.navigateBack(
        this.detalheTipo === 'venda' ? '/comercial/vendas/listar' : '/comercial/orcamentos/listar'
      );
      return;
    }

    if (this.modoPdv) {
      this.router.navigate(['/comercial/vendas/listar'], { replaceUrl: true });
      return;
    }

    switch (this.origemTipo) {
      case 'ATENDIMENTO':
        this.navigationHistoryService.navigateBack(`/chamados/detalhes/${this.origemId}`, ['/chamados/detalhes', this.origemId]);
        return;
      case 'MANUTENCAO':
        this.navigationHistoryService.navigateBack(`/manutencao/detalhes/${this.origemId}`, ['/manutencao/detalhes', this.origemId]);
        return;
      case 'AVULSO':
        this.navigationHistoryService.navigateBack(`/ordens-servico/detalhes/${this.origemId}`, ['/ordens-servico/detalhes', this.origemId]);
        return;
      default:
        this.navigationHistoryService.navigateBack('/comercial/orcamentos/listar');
    }
  }

  private dadosPdf(): DadosComerciaisPdf {
    const registro = this.registroAtual;
    const gravado = this.somenteLeitura && registro;
    const total = gravado ? Number(registro.total_geral) : this.totalComercialAtual;
    const desconto = gravado ? Number(registro.total_desconto || 0)
      : this.itens.reduce((soma, i) => soma + Number(i.valor_desconto || 0), Number(this.descontoFinanceiro || 0));
    const endereco = [this.endereco.trim(), this.numero || '', this.complemento.trim(), this.bairro.trim(), this.cidade.trim(), this.uf.trim(),
      this.cep.trim() ? 'CEP ' + this.cep.trim() : '']
      .filter(Boolean).join(', ');
    const porForma = new Map<string, number>();
    if (this.ehFluxoVenda && this.venda?.status === 'FINALIZADA') {
      for (const pagamento of this.venda.pagamentos || []) {
        const forma = this.formaPagamentoLabel(pagamento.forma_pagamento);
        const centavos = Math.round(pagamento.valor_pago * 100);
        if (centavos > 0) porForma.set(forma, (porForma.get(forma) ?? 0) + centavos);
      }
      const forma = this.venda.forma_pagamento;
      if (!porForma.size && forma && forma !== 'MULTIPLO' && total > 0) {
        porForma.set(this.formaPagamentoLabel(forma), Math.round(total * 100));
      }
    }
    return {
      cliente: {
        codigo: this.codigoCliente, nome: this.clienteNomeExibicao, documento: this.clienteDocumento, endereco,
        contato: this.contato, telefone: this.telefone, celular: this.celular, email: this.email
      },
      venda: this.ehFluxoVenda, dataVenda: this.venda?.data_venda,
      codigo: registro?.id, itens: gravado ? registro.itens : this.itens, desconto, total,
      acrescimo: gravado ? Number(registro.total_acrescimo || 0) : this.acrescimoFinanceiro,
      pagamentos: Array.from(porForma, ([forma, valor]) => ({ forma, valor: valor / 100 }))
    };
  }

  public get podeExportarPdf(): boolean {
    if (!this.ehFluxoVenda) return !!this.orcamento?.id;
    return !!this.venda?.id && this.venda.status === 'FINALIZADA' && this.somenteLeitura;
  }

  public get osDoLaudo(): number | null {
    if (!this.ehFluxoVenda || this.venda?.status !== 'FINALIZADA') return null;
    return this.venda.id_ordem_servico || (this.origemTipo === 'AVULSO' && this.origemId > 0 ? this.origemId : null);
  }

  public async exportarPdf(): Promise<void> {
    const osId = this.osDoLaudo;
    if (!this.podeExportarPdf || this.processando || (!osId && (this.carregandoDadosCliente || this.consultandoCliente))) return;

    const elemento = document.getElementById('comercial-detalhes-pdf');
    this.processando = true;
    this.mensagemProcessamento = 'Exportando PDF...';
    try {
      if (osId && this.venda) {
        const venda = this.venda;
        const aba = this.pdfExportService.abrirAbaPdf();
        try {
          const os = await firstValueFrom(this.comercialService.contextoOs(osId));
          await this.pdfExportService.exportarOrdem(os, 'saida', venda, forma => this.formaPagamentoLabel(forma), aba);
        } catch (erro) {
          if (!aba.closed) aba.close();
          throw new Error(getHttpErrorMessage(erro, 'Não foi possível gerar o laudo técnico. Tente novamente nos detalhes da OS.'));
        }
      } else {
        await this.pdfExportService.exportarComercial(elemento, this.dadosPdf());
      }
    } catch (error) {
      console.error('Erro ao exportar PDF comercial:', error);
      this.toastService.error(error instanceof Error ? error.message : 'Não foi possível exportar o PDF.');
    } finally {
      this.processando = false;
      this.mensagemProcessamento = 'Salvando orçamento...';
    }
  }

  public novoPdv(): void {
    if (!this.modoPdv || this.somenteLeitura || this.processando || this.vendaPendente) {
      return;
    }

    this.editandoCliente = false;
    this.venda = null;
    this.orcamento = null;
    this.itens = [];
    this.validadeEm = this.todayInputDate();
    this.validadeDate = this.inputDateToDate(this.validadeEm);
    this.descontoFinanceiro = 0;
    this.acrescimoFinanceiro = 0;
    this.observacoes = '';
    this.motivoRejeicao = '';
    this.catalogoPesquisa = '';
    this.origemTipo = '';
    this.origemId = 0;
    from(this.router.navigate(['/comercial/pdv'], { replaceUrl: true }))
      .pipe(takeUntilDestroyed(this.cicloDeVida))
      .subscribe(() => {
        this.restaurarVendaPendente('pdv');
        this.inicializarNovaVendaPdv();
      });
  }

  public get subtotalItens(): number {
    return this.itens.reduce((total, item) => total + Number(item.valor_total || 0), 0);
  }

  public get totalComercialAtual(): number {
    if (this.ehFluxoVenda || !this.somenteLeitura) {
      return Number(Math.max(this.subtotalItens - Number(this.descontoFinanceiro || 0) + Number(this.acrescimoFinanceiro || 0), 0).toFixed(2));
    }

    return Number(this.registroAtual?.total_geral || 0);
  }

  public get ehFluxoVenda(): boolean {
    return this.modoPdv || this.detalheTipo === 'venda';
  }

  public get registroAtual(): Orcamento | Venda | null {
    return this.ehFluxoVenda ? this.venda : this.orcamento;
  }

  public get clienteNomeExibicao(): string {
    return this.clienteNome.trim() || this.registroAtual?.cliente_nome?.toUpperCase() || 'CLIENTE NÃO INFORMADO';
  }

  public get orcamentoBloqueado(): boolean {
    if (this.vendaPendente || this.venda?.status === 'CANCELADA') return true;
    if (this.ehFluxoVenda && !this.somenteLeitura) {
      return false;
    }

    return this.somenteLeitura || this.orcamento?.status === 'APROVADO' || this.orcamento?.status === 'REJEITADO';
  }

  public get podeReabrirOrcamento(): boolean {
    return !this.ehFluxoVenda
      && (this.orcamento?.status === 'REJEITADO' || this.orcamento?.status === 'APROVADO')
      && this.orcamento?.origem_tipo !== 'PDV';
  }

  public get tituloTela(): string {
    if(this.ehOrcamentoOs && this.origemId > 0) return (this.ehFluxoVenda ? 'Venda' : 'Orçamento') + ' da OS #' + this.origemId;
    if (this.somenteLeitura && !this.modoPdv) {
      return this.detalheTipo === 'venda' ? 'Detalhes da venda' : 'Detalhes do orçamento';
    }

    if (this.ehFluxoVenda && this.modoEdicao) {
      return 'Editar venda';
    }

    if (this.modoPdv) {
      return 'Venda direta';
    }

    if (this.modoEdicao) {
      return 'Editar orçamento';
    }

    return this.orcamento?.id === 0 ? 'Novo orçamento' : 'Orçamento';
  }

  public get descricaoTela(): string {
    if (this.somenteLeitura && this.detalheTipo === 'venda') {
      return this.venda
        ? `Venda #${formatarCodigo(this.venda.id)} para ${this.clienteNomeExibicao}`
        : 'Consulta detalhada da venda';
    }

    if (this.modoEdicao && this.detalheTipo === 'venda') {
      return this.venda
        ? `Venda #${formatarCodigo(this.venda.id)} para ${this.clienteNomeExibicao}`
        : 'Edicao da venda';
    }

    if (this.modoPdv) {
      return this.venda?.id
        ? `Venda #${formatarCodigo(this.venda.id)} para ${this.clienteNomeExibicao}`
        : 'Venda direta no caixa';
    }

    if (this.modoEdicao) {
      return this.orcamento
        ? `Orcamento #${formatarCodigo(this.orcamento.id)} para ${this.clienteNomeExibicao}`
        : 'Edicao do orçamento';
    }

    if (this.somenteLeitura) {
      return this.orcamento
        ? `Orcamento #${formatarCodigo(this.orcamento.id)} para ${this.clienteNomeExibicao}`
        : 'Consulta detalhada do orçamento';
    }

    if (this.orcamento?.origem_tipo === 'LIVRE') {
      return this.orcamento
        ? `Orcamento #${formatarCodigo(this.orcamento.id)} para ${this.clienteNomeExibicao}`
        : 'Orçamento livre';
    }

    return this.orcamento
      ? `Orçamento da origem ${this.orcamento.origem_tipo} #${formatarCodigo(this.origemReferenciaId)} para ${this.clienteNomeExibicao}`
      : '';
  }

  public get origemReferenciaId(): number {
    if (!this.orcamento) {
      return this.origemId;
    }

    return Number(this.orcamento.id_ordem_servico || this.orcamento.id_chamado || this.orcamento.id_manutencao || this.origemId || 0);
  }

  public get clienteEditavel(): boolean {
    if (this.ehFluxoVenda) {
      return !this.somenteLeitura && !this.orcamentoBloqueado;
    }

    return !this.somenteLeitura
      && !this.orcamentoBloqueado
      && (this.orcamento?.origem_tipo === 'LIVRE' || this.orcamento?.origem_tipo === 'PDV');
  }



  public get pagamentoMultiploAtivo(): boolean {
    return this.pagamentosPreenchidos.length > 1;
  }

  public get totalPagoInformado(): number {
    return this.pagamentosEdicao.reduce((total, pagamento) => total + Number(pagamento.valor_informado || 0), 0);
  }

  public get pagamentosPreenchidos(): PagamentoEdicao[] {
    return this.pagamentosEdicao.filter((pagamento) => Number(pagamento.valor_informado || 0) > 0);
  }

  public get trocoPagamento(): number {
    return Number(Math.max(this.totalPagoInformado - this.totalComercialAtual, 0).toFixed(2));
  }

  public get saldoPagamento(): number {
    return Number(Math.max(this.totalComercialAtual - this.totalPagoInformado, 0).toFixed(2));
  }

  public produtoSelecionado(item: ItemEdicao): Produto | undefined {
    return this.produtos.find((entry) => Number(entry.codigo) === Number(item.id_produto));
  }

  public servicoSelecionado(item: ItemEdicao): ServicoComercial | undefined {
    return this.servicos.find((entry) => Number(entry.codigo) === Number(item.codigo_servico));
  }

  private carregarCatalogo(): void {
    this.produtoService.listarAtivos().subscribe({
      next: (response) => {
        this.produtos = response;
        this.atualizarAtalhosCatalogo();
      }
    });
    this.servicoService.listarAtivos().subscribe({
      next: (response) => {
        this.servicos = response;
        this.atualizarAtalhosCatalogo();
      }
    });
  }

  private atualizarAtalhosCatalogo(): void {
    const atalhosProdutos = this.produtos.slice(0, 4).map((produto) => ({
      tipo_item: 'PRODUTO' as const,
      codigo: produto.codigo,
      nome: produto.nome,
      descricao: produto.descricao,
      valor: Number(produto.valor_venda || 0)
    }));

    const atalhosServicos = this.servicos.slice(0, 2).map((servico) => ({
      tipo_item: 'SERVICO' as const,
      codigo: servico.codigo,
      nome: servico.nome,
      descricao: servico.descricao,
      valor: Number(servico.valor_padrao || 0)
    }));

    this.atalhosCatalogo = [...atalhosProdutos, ...atalhosServicos].slice(0, 6);
  }



  private validarValidadeOrcamento(): boolean {
    if (this.ehFluxoVenda) {
      return true;
    }

    if (this.validadeEm?.trim()) {
      return true;
    }

    this.toastService.warning('A validade do orçamento e obrigatoria.');
    return false;
  }

  private montarPayloadOrcamento() {
    return {
      id_orcamento: this.orcamento?.id || 0,
      validade_em: this.comercialService.formatarData(this.validadeEm),
      desconto_financeiro: Number(this.descontoFinanceiro || 0),
      acrescimo_financeiro: Number(this.acrescimoFinanceiro || 0),
      cliente_nome: this.clienteNome,
      cliente_documento: this.clienteDocumento,
      cep: this.cep,
      endereco: this.endereco,
      numero: this.numero,
      complemento: this.complemento,
      bairro: this.bairro,
      cidade: this.cidade,
      uf: this.uf,
      telefone: this.telefone,
      celular: this.celular,
      email: this.email,
      contato: this.contato,
      observacoes: this.observacoes,
      itens: this.itens.map((item, index) => ({
        tipo_item: item.tipo_item,
        id_produto: item.tipo_item === 'PRODUTO' ? Number(item.id_produto || 0) || null : null,
        codigo_servico: item.tipo_item === 'SERVICO' ? Number(item.codigo_servico || 0) || null : null,
        descricao: item.descricao,
        quantidade: Number(item.quantidade || 0),
        valor_unitario: Number(item.valor_unitario || 0),
        percentual_desconto: Number(item.percentual_desconto || 0),
        valor_desconto: Number(item.valor_desconto || 0),
        ordem: index + 1
      }))
    };
  }

  private persistirOrcamento(onSuccess: () => void, onError: (error: unknown) => void): void {
    if (!this.itens.length) {
      this.processando = false;
      this.toastService.warning('Adicione ao menos um item antes de salvar o orcamento.');
      return;
    }

    if (this.orcamento) {
      const novo = !this.orcamento.id;
      const dados = this.montarPayloadOrcamento();
      const salvar = novo ? this.comercialService.criarOrcamentoComItens(dados) : this.comercialService.atualizarItens(dados);
      salvar.subscribe({
        next: (response) => {
          this.preencherOrcamento(response);
          if (novo) this.router.navigate(['/comercial/orcamentos/editar', response.id], { replaceUrl: true });
          onSuccess();
        },
        error: (error) => onError(error)
      });
      return;
    }

    this.processando = false;
    this.toastService.warning('Abra o orcamento pela OS.');
  }

  private executarAprovacaoOrcamento(): void {
    if (!this.orcamento) {
      this.processando = false;
      return;
    }
    this.registrarVenda({
      tipo: 'aprovar',
      dados: {
        id_orcamento: this.orcamento.id,
        forma_pagamento: this.formaPagamento,
        observacoes: this.observacoes,
        pagamentos: this.montarPagamentosVenda()
      }
    });
  }

  private restaurarVendaPendente(contexto: string): void {
    const usuario = sessionStorage.getItem('userName') || '';
    const contextoVenda = JSON.stringify([usuario, contexto]);
    this.chaveSessaoVenda = 'venda:pendente:catalogo-v2:' + contextoVenda;
    if (sessionStorage.getItem('venda:pendente:' + contextoVenda)
        || sessionStorage.getItem('venda:pendente:codigo:' + contextoVenda)) {
      this.toastService.warning('Há uma venda pendente anterior à mudança dos códigos. Confira o histórico de vendas antes de registrar novamente.');
    }
    const registro = sessionStorage.getItem(this.chaveSessaoVenda);
    this.vendaPendente = registro ? JSON.parse(registro) as VendaPendente : null;
  }

  private registrarVenda(comando: ComandoVenda): void {
    if (this.vendaPendente) return;
    try {
      const chave = this.novaChaveVenda();
      const registro = JSON.stringify({ ...comando, chave });
      sessionStorage.setItem(this.chaveSessaoVenda, registro);
      this.vendaPendente = JSON.parse(registro) as VendaPendente;
    } catch {
      this.processando = false;
      this.toastService.error('Não foi possível guardar a operação. A venda não foi enviada.');
      return;
    }
    this.enviarVendaPendente(this.vendaPendente);
  }

  public repetirVendaPendente(): void {
    if (!this.processando && this.vendaPendente) this.enviarVendaPendente(this.vendaPendente);
  }

  private enviarVendaPendente(operacao: VendaPendente): void {
    this.processando = true;
    this.mensagemProcessamento = operacao.tipo === 'rascunho' ? 'Salvando rascunho...' : 'Confirmando venda...';
    this.comercialService.executarVenda(operacao).pipe(takeUntilDestroyed(this.cicloDeVida)).subscribe({
      next: venda => {
        this.limparVendaPendente();
        if (operacao.tipo === 'rascunho' && venda.status === 'RASCUNHO') {
          this.preencherVenda(venda);
          this.toastService.success('Rascunho salvo.');
          if (operacao.abrirPagamento) {
            if (Number(venda.total_geral) > 0) {
              this.verificarCaixaAntesDoPagamento();
            } else {
              this.registrarVenda({ tipo: 'criar', dados: { ...operacao.dados, pagamentos: [] } });
            }
          }
          return;
        }

        this.somenteLeitura = true;
        this.venda = venda;
        this.fecharModalPagamentoVenda();
        if (operacao.tipo === 'editar') {
          this.toastService.success('Venda atualizada.');
          this.router.navigate(['/comercial/vendas/listar'], { replaceUrl: true });
          return;
        }
        this.toastService.success(venda.id ? 'Venda confirmada.' : 'OS concluída sem cobrança.');
        if (venda.id && venda.status === 'FINALIZADA') {
          this.dialog.open(this.modalPdfVenda, {
            width: '420px', ariaLabelledBy: 'tituloPdfVenda', autoFocus: '#dispensarPdf'
          }).beforeClosed().pipe(takeUntilDestroyed(this.cicloDeVida)).subscribe(async gerar => {
            if (gerar === true) await this.exportarPdf();
            this.continuarAposVenda(venda);
          });
        } else {
          this.continuarAposVenda(venda);
        }
      },
      error: erro => {
        this.processando = false;
        if (vendaPodeTerSidoGravada(erro)) {
          this.fecharModalPagamentoVenda();
          this.toastService.warning('A confirmação está pendente. Tente novamente com a mesma operação.');
          return;
        }
        this.limparVendaPendente();
        this.informarErroVenda(erro, 'Não foi possível concluir a operação da venda.');
      }
    });
  }

  private continuarAposVenda(venda: Venda): void {
    if (venda.id_ordem_servico || this.origemTipo === 'AVULSO') {
      this.router.navigate(['/ordens-servico/quadro'], { replaceUrl: true });
    } else if (this.modoPdv) {
      this.somenteLeitura = false;
      this.novoPdv();
    } else {
      this.router.navigate(['/comercial/vendas/detalhes', venda.id]);
    }
  }

  private limparVendaPendente(): void {
    this.processando = false;
    this.vendaPendente = null;
    sessionStorage.removeItem(this.chaveSessaoVenda);
  }

  private novaChaveVenda(): string {
    const bytes = globalThis.crypto.getRandomValues(new Uint8Array(16));
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    const hex = Array.from(bytes, byte => byte.toString(16).padStart(2, '0')).join('');
    return [hex.slice(0, 8), hex.slice(8, 12), hex.slice(12, 16), hex.slice(16, 20), hex.slice(20)].join('-');
  }

  private carregarOrcamento(): void {
    this.carregando = true;
    this.comercialService.buscarOrcamentoPorOrigem(this.origemTipo, this.origemId).subscribe({
      next: (response) => {
        this.preencherOrcamento(response);
        this.carregando = false;
      },
      error: () => {
        this.carregando = false;
        this.toastService.error('Nao foi possivel carregar o orçamento desta origem.');
      }
    });
  }

  private carregarOrcamentoPorId(id: number): void {
    this.carregando = true;
    this.comercialService.buscarOrcamentoPorId(id).subscribe({
      next: (response) => {
        this.preencherOrcamento(response);
        this.carregando = false;
      },
      error: () => {
        if (this.modoPdv) {
          this.inicializarNovaVendaPdv();
          return;
        }
        this.carregando = false;
        this.toastService.error(this.somenteLeitura ? 'Nao foi possivel carregar os detalhes.' : 'Nao foi possivel carregar o PDV.');
      }
    });
  }

  private carregarVendaDetalhe(id: number): void {
    this.carregando = true;
    this.comercialService.buscarVendaPorId(id).subscribe({
      next: (response) => {
        this.preencherVenda(response);
        this.carregando = false;
      },
      error: () => {
        this.carregando = false;
        this.toastService.error('Nao foi possivel carregar os detalhes da venda.');
      }
    });
  }

  private carregarOrcamentoParaVenda(id: number): void {
    this.carregando = true;
    this.comercialService.buscarOrcamentoPorId(id).subscribe({
      next: (response) => {
        if (response.id_ordem_servico || response.id_chamado) {
          this.carregando = false;
          this.toastService.warning('Abra a venda pela OS.');
          const destino = response.id_ordem_servico ? ['/ordens-servico/detalhes', response.id_ordem_servico] : ['/comercial/orcamentos/listar'];
          this.router.navigate(destino, { replaceUrl: true });
          return;
        }
        this.preencherVendaRascunhoPorOrcamento(response);
        this.carregando = false;
      },
      error: () => {
        this.carregando = false;
        this.toastService.error('Nao foi possivel carregar o orcamento para gerar a venda.');
      }
    });
  }

  private inicializarVendaOs(): void {
    this.carregando = true;
    forkJoin({
      os: this.comercialService.contextoOs(this.origemId),
      venda: this.comercialService.buscarVendaPorOs(this.origemId),
      orcamento: this.comercialService.buscarOrcamentoPorOrigem('AVULSO', this.origemId).pipe(
        catchError(erro => erro.status === 404 ? of(null) : throwError(() => erro))
      )
    }).subscribe({
      next: ({ os, venda, orcamento }) => {
        this.carregando = false;
        this.statusOs = os.status_atendimento;
        if (venda?.status === 'FINALIZADA' && this.vendaPendente) {
          this.preencherVenda(venda);
          return;
        }
        if (venda?.status === 'FINALIZADA') {
          this.router.navigate(venda.id
            ? ['/comercial/vendas/detalhes', venda.id]
            : ['/ordens-servico/detalhes', os.id], { replaceUrl: true });
          return;
        }
        if (os.status_atendimento === 4 || os.status_atendimento === 6) {
          this.toastService.warning('A OS está cancelada ou concluída.');
          this.router.navigate(['/ordens-servico/detalhes', os.id], { replaceUrl: true });
          return;
        }
        if (orcamento && !['APROVADO', 'REJEITADO'].includes(orcamento.status)) {
          this.toastService.warning('Aprove ou reprove o orçamento da OS antes de avançar.');
          this.router.navigate(['/ordens-servico/detalhes', os.id], { replaceUrl: true });
          return;
        }
        if (venda) {
          this.preencherVenda(venda);
          return;
        }
        this.inicializarNovaVendaPdv();
        this.venda!.origem_tipo = 'AVULSO';
        this.venda!.id_ordem_servico = os.id;
        if (orcamento?.status === 'APROVADO') {
          // A venda é independente do orçamento e usa os valores aprovados, inclusive descontos explícitos.
          this.itens = orcamento.itens.map((item, index) => ({
            ...item, chave: 'os-' + os.id + '-' + index, ordem: index + 1, desconto_definido: true
          }));
          this.descontoFinanceiro = Number(orcamento.desconto_financeiro || 0);
          this.acrescimoFinanceiro = Number(orcamento.acrescimo_financeiro || 0);
        }
        this.clienteNome = os.nome_cliente;
        this.clienteDocumento = os.cpf_cnpj || '';
        this.venda!.cliente_nome = this.clienteNome;
        this.venda!.cliente_documento = this.clienteDocumento;
        this.observacoes = 'Venda referente à OS #' + os.id;
        this.carregarDadosComplementaresCliente();
      },
      error: erro => {
        this.carregando = false;
        this.toastService.error(getHttpErrorMessage(erro, 'Não foi possível consultar a venda da OS.'));
      }
    });
  }

  private inicializarNovaVendaPdv(): void {
    this.carregando = false;
    this.orcamento = null;
    this.venda = {
      id: 0,
      codigo: null,
      id_orcamento: null,
      origem_tipo: 'PDV',
      cliente_nome: 'CONSUMIDOR FINAL',
      cliente_documento: null,
      status: 'RASCUNHO',
      data_venda: new Date().toISOString(),
      forma_pagamento: 'PIX',
      subtotal: 0,
      total_desconto: 0,
      total_acrescimo: 0,
      total_geral: 0,
      observacoes: null,
      itens: [],
      pagamentos: []
    };
    this.clienteNome = this.venda.cliente_nome;
    this.clienteDocumento = '';
    this.limparDadosComplementaresCliente();
    this.carregarDadosComplementaresCliente();
    this.formaPagamento = 'PIX';
    this.inicializarPagamentosEdicao();
    this.observacoes = '';
    this.motivoRejeicao = '';
    this.catalogoPesquisa = '';
    this.resultadosCatalogo = [];
    this.indiceResultadoAtivo = 0;
    this.itens = [];
  }

  private recarregarContexto(): void {
    if (this.modoPdv) {
      if (this.venda?.id) {
        this.carregarVendaDetalhe(this.venda.id);
      } else if (this.orcamento?.id) {
        this.carregarOrcamentoParaVenda(this.orcamento.id);
      } else {
        this.inicializarNovaVendaPdv();
      }
      return;
    }

    if (this.detalheTipo === 'venda' && this.venda?.id) {
      this.carregarVendaDetalhe(this.venda.id);
      return;
    }

    this.carregarOrcamento();
  }

  private preencherOrcamento(response: Orcamento): void {
    this.orcamento = response;
    if (response.id_ordem_servico) {
      this.origemTipo = 'AVULSO';
      this.origemId = response.id_ordem_servico;
    }
    this.clienteNome = response.cliente_nome || '';
    this.clienteDocumento = response.cliente_documento || '';
    this.limparDadosComplementaresCliente();
    this.carregarDadosComplementaresCliente();
    this.validadeEm = this.inputDate(response.validade_em) || this.todayInputDate();
    this.validadeDate = this.inputDateToDate(this.validadeEm);
    this.descontoFinanceiro = Number(response.desconto_financeiro || 0);
    this.acrescimoFinanceiro = Number(response.acrescimo_financeiro || 0);
    this.observacoes = response.observacoes || '';
    this.inicializarPagamentosEdicao();
    this.motivoRejeicao = '';
    this.catalogoPesquisa = '';
    this.resultadosCatalogo = [];
    this.indiceResultadoAtivo = 0;
    this.itens = (response.itens || []).map((item, index) => ({
      ...item,
      chave: `${response.id}-${item.id || index}`,
      quantidade: Number(item.quantidade || 0),
      valor_unitario: Number(item.valor_unitario || 0),
      percentual_desconto: Number(item.percentual_desconto || 0),
      valor_desconto: Number(item.valor_desconto || 0),
      valor_total: Number(item.valor_total || 0),
      ordem: item.ordem || index + 1
    }));

    if ("LIVRE".toLowerCase() === (response.origem_tipo || '').toLowerCase()) {
      if (response.status === 'APROVADO' || response.status === 'REJEITADO') {
        this.removerOrcamentoLivreEmSessao();
      } else {
        this.salvarOrcamentoLivreEmSessao(response.id);
      }
    }
  }

  private preencherVenda(response: Venda): void {
    if(response.id_ordem_servico){this.origemTipo='AVULSO';this.origemId=response.id_ordem_servico;}
    this.orcamento = null;
    this.venda = response;
    this.clienteNome = response.cliente_nome || '';
    this.clienteDocumento = response.cliente_documento || '';
    this.limparDadosComplementaresCliente();
    this.carregarDadosComplementaresCliente();
    this.formaPagamento = this.normalizarFormaPagamento(response.forma_pagamento || 'PIX');
    this.observacoes = response.observacoes || '';
    this.motivoRejeicao = '';
    this.catalogoPesquisa = '';
    this.resultadosCatalogo = [];
    this.indiceResultadoAtivo = 0;
    this.itens = (response.itens || []).map((item, index) => ({
      ...item,
      chave: `${response.id || 'nova'}-${item.id || index}`,
      desconto_definido: response.id > 0 && response.status !== 'RASCUNHO' ? true : item.desconto_definido,
      quantidade: Number(item.quantidade || 0),
      valor_unitario: Number(item.valor_unitario || 0),
      percentual_desconto: Number(item.percentual_desconto || 0),
      valor_desconto: Number(item.valor_desconto || 0),
      valor_total: Number(item.valor_total || 0),
      ordem: item.ordem || index + 1
    }));
    const descontoItens = this.itens.reduce((total, item) => total + Number(item.valor_desconto || 0), 0);
    this.descontoFinanceiro = Number(Math.max(Number(response.total_desconto || 0) - descontoItens, 0).toFixed(2));
    this.acrescimoFinanceiro = Number(response.total_acrescimo || 0);
    this.inicializarPagamentosEdicao(this.formaPagamento, Number(response.total_geral || 0), response.pagamentos || []);
  }

  private preencherVendaRascunhoPorOrcamento(response: Orcamento): void {
    this.orcamento = response;
    this.venda = {
      id: 0,
      codigo: null,
      id_orcamento: response.id,
      origem_tipo: response.origem_tipo || 'LIVRE',
      cliente_nome: response.cliente_nome || 'Cliente nao informado',
      cliente_documento: response.cliente_documento || null,
      status: 'RASCUNHO',
      data_venda: new Date().toISOString(),
      forma_pagamento: 'PIX',
      subtotal: Number(response.subtotal || 0),
      total_desconto: Number(response.total_desconto || 0),
      total_acrescimo: Number(response.total_acrescimo || 0),
      total_geral: Number(response.total_geral || 0),
      observacoes: response.observacoes || null,
      itens: [],
      pagamentos: []
    };
    this.clienteNome = response.cliente_nome || '';
    this.clienteDocumento = response.cliente_documento || '';
    this.limparDadosComplementaresCliente();
    this.carregarDadosComplementaresCliente();
    this.descontoFinanceiro = Number(response.desconto_financeiro || 0);
    this.acrescimoFinanceiro = Number(response.acrescimo_financeiro || 0);
    this.observacoes = response.observacoes || '';
    this.formaPagamento = 'PIX';
    this.inicializarPagamentosEdicao();
    this.motivoRejeicao = '';
    this.catalogoPesquisa = '';
    this.resultadosCatalogo = [];
    this.indiceResultadoAtivo = 0;
    this.itens = (response.itens || []).map((item, index) => ({
      ...item,
      chave: `${response.id || 'orc'}-${item.id || index}`,
      quantidade: Number(item.quantidade || 0),
      valor_unitario: Number(item.valor_unitario || 0),
      percentual_desconto: Number(item.percentual_desconto || 0),
      valor_desconto: Number(item.valor_desconto || 0),
      valor_total: Number(item.valor_total || 0),
      ordem: item.ordem || index + 1
    }));
  }

  private preencherClienteEncontrado(cliente: Cliente, exibirMensagem = true): void {
    this.codigoCliente = codigoDoCliente(cliente);
    if (exibirMensagem) this.editandoCliente = false;
    this.clienteEncontrado = true;
    this.clienteNome = cliente.nome || this.clienteNome;
    this.clienteDocumento = cliente.documento || '';
    this.cep = cliente.cep || '';
    this.endereco = cliente.endereco || '';
    this.numero = cliente.numero ?? null;
    this.complemento = cliente.complemento || '';
    this.bairro = cliente.bairro || '';
    this.cidade = cliente.cidade || '';
    this.uf = cliente.uf || '';
    this.telefone = cliente.telefone || '';
    this.celular = cliente.celular || '';
    this.email = cliente.email || '';
    this.contato = cliente.contato || '';
    this.contextoDadosCliente = this.contextoAtualCliente();
    if (exibirMensagem) {
      this.toastService.success('Cliente carregado com sucesso.');
    }
  }

  private montarPayloadVenda() {
    const formaPagamento = this.determinarFormaPagamentoPrincipal();
    return {
      ...(this.origemTipo === 'AVULSO' ? {acrescimo_financeiro: Number(this.acrescimoFinanceiro || 0)} : {}),
      desconto_financeiro: Number(this.descontoFinanceiro || 0),
      cliente_nome: this.clienteNome,
      cliente_documento: this.clienteDocumento,
      cep: this.cep,
      endereco: this.endereco,
      numero: this.numero,
      complemento: this.complemento,
      bairro: this.bairro,
      cidade: this.cidade,
      uf: this.uf,
      telefone: this.telefone,
      celular: this.celular,
      email: this.email,
      contato: this.contato,
      forma_pagamento: formaPagamento,
      observacoes: this.observacoes,
      pagamentos: this.montarPagamentosVenda(),
      itens: this.itens.map((item, index) => ({
        tipo_item: item.tipo_item,
        id_produto: item.tipo_item === 'PRODUTO' ? Number(item.id_produto || 0) || null : null,
        codigo_servico: item.tipo_item === 'SERVICO' ? Number(item.codigo_servico || 0) || null : null,
        descricao: item.descricao,
        quantidade: Number(item.quantidade || 0),
        valor_unitario: Number(item.valor_unitario || 0),
        percentual_desconto: Number(item.percentual_desconto || 0),
        valor_desconto: Number(item.valor_desconto || 0),
        desconto_definido: item.desconto_definido,
        ordem: index + 1
      }))
    };
  }

  private montarPagamentosVenda(): PagamentoVenda[] {
    const pagamentos: PagamentoVenda[] = [];

    for (const pagamento of this.pagamentosPreenchidos) {
      const valorInformado = Number(pagamento.valor_informado || 0);
      if (!pagamento.forma_pagamento || valorInformado <= 0) {
        continue;
      }

      pagamentos.push({
        forma_pagamento: pagamento.forma_pagamento,
        valor_pago: Number(valorInformado.toFixed(2))
      });
    }

    return pagamentos;
  }

  private consultaDadosCliente?: import('rxjs').Subscription;

  get carregandoDadosCliente(): boolean {
    return this.consultaDadosCliente?.closed === false;
  }

  private carregarDadosComplementaresCliente(): void {
    this.consultaDadosCliente?.unsubscribe();
    const documento = this.clienteDocumento?.trim();
    const contexto = this.contextoAtualCliente();
    if (!documento) {
      if (this.origemTipo === 'AVULSO' || contexto !== 'CONSUMIDOR FINAL|') return;
      this.consultaDadosCliente = this.empresasService.buscarClientePorId(6).pipe(takeUntilDestroyed(this.cicloDeVida)).subscribe({
        next: cliente => {
          if (this.contextoAtualCliente() !== contexto || cliente?.id !== 6 ||
              cliente.nome.trim().toUpperCase() !== 'CONSUMIDOR FINAL' || cliente.documento?.trim()) return;
          this.preencherClienteEncontrado(cliente, false);
        },
        error: () => this.toastService.warning('Não foi possível localizar o Consumidor Final de código 6.')
      });
      return;
    }

    this.consultaDadosCliente = this.comercialService.buscarClientePorDocumento(documento).pipe(takeUntilDestroyed(this.cicloDeVida)).subscribe({
      next: (response) => {
        if (response && this.contextoAtualCliente() === contexto) {
          this.preencherClienteEncontrado(response, false);
        }
      },
      error: () => {}
    });
  }

  private abrirModalSelecaoCliente(): void {
    const modalElement = document.getElementById('modalSelecaoCliente');
    if (!modalElement) {
      return;
    }

    bootstrap.Modal.getOrCreateInstance(modalElement).show();
  }

  private fecharModalSelecaoCliente(): void {
    const modalElement = document.getElementById('modalSelecaoCliente');
    if (!modalElement) {
      return;
    }

    bootstrap.Modal.getOrCreateInstance(modalElement).hide();
  }

  private verificarCaixaAntesDoPagamento(): void {
    this.processando = true;
    this.mensagemProcessamento = 'Verificando caixa...';
    this.comercialService.validarPendenciasCaixa().pipe(takeUntilDestroyed(this.cicloDeVida)).subscribe({
      next: () => {
        this.processando = false;
        this.abrirModalPagamentoVenda();
      },
      error: erro => {
        this.processando = false;
        this.informarErroVenda(erro, 'Não foi possível verificar o caixa. Tente novamente.');
      }
    });
  }

  private informarErroVenda(erro: unknown, fallback: string): void {
    const mensagem = getHttpErrorMessage(erro, fallback);
    if (!mensagem.startsWith('Caixa pendente.')) {
      this.toastService.error(mensagem);
      return;
    }
    this.fecharModalPagamentoVenda();
    this.dialog.open(this.modalCaixaPendente, {
      data: mensagem.slice('Caixa pendente.'.length).trim(),
      width: '460px', maxWidth: '95vw', ariaLabelledBy: 'tituloCaixaPendente'
    });
  }

  public abrirModalPagamentoVenda(): void {
    if (this.venda?.status !== 'FINALIZADA') {
      this.inicializarPagamentosEdicao('DINHEIRO', this.totalComercialAtual);
      this.aoAlterarValorPagamento();
    }
    this.exibirObservacoesPagamento = false;
    this.modalPagamentoVendaAberto = true;
    document.body.classList.add('modal-open');
  }

  public fecharModalPagamentoVenda(): void {
    this.modalPagamentoVendaAberto = false;
    document.body.classList.remove('modal-open');
  }

  private inicializarPagamentosEdicao(formaPagamento = '', valorTotal = 0, pagamentos: PagamentoVenda[] = []): void {
    const formaNormalizada = this.normalizarFormaPagamento(formaPagamento);
    const pagamentosNormalizados = pagamentos
      .filter((pagamento) => !!pagamento?.forma_pagamento && (Number(pagamento?.valor_pago || 0) + Number(pagamento?.troco || 0)) > 0)
      .map((pagamento) => ({
        forma_pagamento: this.normalizarFormaPagamento(pagamento.forma_pagamento || ''),
        valor_pago: (Number(pagamento.valor_pago || 0) + Number(pagamento.troco || 0))
      }));

    if (pagamentosNormalizados.length) {
      this.pagamentosEdicao = this.formasPagamentoDisponiveis.map((forma) => ({
        forma_pagamento: forma,
        valor_informado: pagamentosNormalizados
          .filter((pagamento) => pagamento.forma_pagamento === forma)
          .reduce((total, pagamento) => total + pagamento.valor_pago, 0)
      }));
      return;
    }

    this.pagamentosEdicao = this.formasPagamentoDisponiveis.map((forma) => ({
      forma_pagamento: forma,
      valor_informado: formaNormalizada && forma === formaNormalizada && formaNormalizada !== 'MULTIPLO'
        ? Number(valorTotal || 0)
        : 0
    }));
  }

  private determinarFormaPagamentoPrincipal(): string {
    const pagamentos = this.pagamentosPreenchidos;
    if (!pagamentos.length) {
      return this.formaPagamento || 'PIX';
    }

    if (pagamentos.length === 1) {
      return pagamentos[0].forma_pagamento || 'PIX';
    }

    return 'MULTIPLO';
  }

  private normalizarFormaPagamento(forma: string | null | undefined): string {
    return (forma || '').toUpperCase() === 'CARTAO' ? 'CARTAO_CREDITO' : (forma || 'PIX');
  }

  private validarPagamentosVenda(exibirToast = true): boolean {
    const dinheiro = this.pagamentosEdicao.filter(p => p.forma_pagamento === 'DINHEIRO')
      .reduce((total, p) => total + Math.round(Number(p.valor_informado || 0) * 100), 0);
    if (Math.round(this.trocoPagamento * 100) > dinheiro) {
      if (exibirToast) this.toastService.warning('O troco deve sair do dinheiro recebido. Ajuste os valores das demais formas de pagamento.');
      return false;
    }

    if (!this.pagamentosPreenchidos.length) {
      if (exibirToast) {
        this.toastService.warning('Informe ao menos uma forma de pagamento para finalizar a venda.');
      }
      return false;
    }

    if (this.saldoPagamento > 0) {
      if (exibirToast) {
        this.toastService.warning('O valor informado ainda nao cobre o total da venda.');
      }
      return false;
    }

    return true;
  }

  private prepararPreenchimentoManualCliente(): void {
    this.clientesEncontrados = [];
    this.toastService.info('Cliente nao encontrado. Voce pode preencher os dados manualmente.');
  }

  private contextoAtualCliente(): string {
    const nome = this.clienteNome?.trim().toUpperCase() || '';
    const documento = (this.clienteDocumento || '').replace(/\D/g, '');
    return `${nome}|${documento}`;
  }

  private moverModaisParaBody(ids: string[]): void {
    ids.forEach(id => {
      const modal = document.getElementById(id);
      const parent = modal?.parentNode;
      if (!modal || !parent || parent === document.body) {
        return;
      }

      this.movedModals.push({ element: modal, parent, nextSibling: modal.nextSibling });
      document.body.appendChild(modal);
    });
  }

  private restaurarModais(): void {
    this.movedModals.forEach(({ element, parent, nextSibling }) => {
      if (nextSibling && parent.contains(nextSibling)) {
        parent.insertBefore(element, nextSibling);
      } else {
        parent.appendChild(element);
      }
    });
    this.movedModals = [];
  }

  private limparDadosComplementaresCliente(): void {
    this.codigoCliente = null;
    this.clienteEncontrado = false;
    this.clientesEncontrados = [];
    this.cep = '';
    this.endereco = '';
    this.numero = null;
    this.complemento = '';
    this.bairro = '';
    this.cidade = '';
    this.uf = '';
    this.telefone = '';
    this.celular = '';
    this.email = '';
    this.contato = '';
  }

  private salvarOrcamentoLivreEmSessao(id: number | null | undefined): void {
    return;
  }

  private recuperarOrcamentoLivreEmSessao(): number {
    return 0;
  }

  private removerOrcamentoLivreEmSessao(): void {
    return;
  }

  private inputDate(value: string | Date | null | undefined): string {
    if (!value) {
      return '';
    }

    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
      return '';
    }

    const month = `${date.getMonth() + 1}`.padStart(2, '0');
    const day = `${date.getDate()}`.padStart(2, '0');
    return `${date.getFullYear()}-${month}-${day}`;
  }

  private datepickerValueToInputDate(value: unknown): string {
    if (!value) {
      return '';
    }

    const date = value instanceof Date ? value : new Date(String(value));
    if (Number.isNaN(date.getTime())) {
      return '';
    }

    return this.inputDate(date);
  }

  private inputDateToDate(value: string | null | undefined): Date | null {
    if (!value) {
      return null;
    }

    const date = new Date(`${value}T00:00:00`);
    return Number.isNaN(date.getTime()) ? null : date;
  }

  private todayInputDate(): string {
    return this.inputDate(new Date());
  }

  private reordenarItens(): void {
    this.itens = this.itens.map((item, index) => ({ ...item, ordem: index + 1 }));
  }

  private buscarResultadosCatalogo(termoBruto: string): CatalogoPesquisaItem[] {
    const termo = termoBruto.trim().toLowerCase();
    if (!termo || this.orcamentoBloqueado || this.somenteLeitura) {
      return [];
    }

    const exatos = produtosPorCodigo(this.produtos, termo);
    const servicosExatos = /^[0-9]{1,10}$/.test(termo)
      ? this.servicos.filter(s => Number(s.codigo) === Number(termo)) : [];
    if (exatos.length || servicosExatos.length) {
      const servicos = servicosExatos;
      this.indiceResultadoAtivo = exatos.length + servicos.length > 1 ? -1 : 0;
      return [
        ...exatos.map(p => ({ tipo_item: 'PRODUTO' as const, codigo: p.codigo,
          nome: p.nome, descricao: p.descricao, valor: Number(p.valor_venda) })),
        ...servicos.map(s => ({ tipo_item: 'SERVICO' as const, codigo: s.codigo,
          nome: s.nome, descricao: s.descricao, valor: Number(s.valor_padrao) }))
      ];
    }
    const produtos: CatalogoPesquisaItem[] = [];
    for (const produto of this.produtos) {
      if (
        produto.nome.trimStart().toLowerCase().startsWith(termo)
        || produto.codigo.toLowerCase().startsWith(termo)
      ) {
        produtos.push({
          tipo_item: 'PRODUTO',
          codigo: produto.codigo,
          nome: produto.nome,
          descricao: produto.descricao,
          valor: Number(produto.valor_venda || 0)
        });
      }
    }

    const servicos: CatalogoPesquisaItem[] = [];
    for (const servico of this.servicos) {
      if (
        servico.nome.trimStart().toLowerCase().startsWith(termo)
        || servico.codigo.toLowerCase().startsWith(termo)
      ) {
        servicos.push({
          tipo_item: 'SERVICO',
          codigo: servico.codigo,
          nome: servico.nome,
          descricao: servico.descricao,
          valor: Number(servico.valor_padrao || 0)
        });
      }
    }

    return [...produtos, ...servicos];
  }
}
