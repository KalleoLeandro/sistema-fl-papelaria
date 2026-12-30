import { provideEnvironmentNgxMask } from 'ngx-mask';
import { provideNativeDateAdapter } from '@angular/material/core';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { of } from 'rxjs';
import { MatDialog, MatDialogRef } from '@angular/material/dialog';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, Router, provideRouter } from '@angular/router';
import { OrcamentoComponent } from './orcamento.component';

describe('Consumidor Final', () => {
  let tela: OrcamentoComponent;
  let http: HttpTestingController;
  const padrao = {id:6,nome:'CONSUMIDOR FINAL',documento:null};
  beforeEach(() => {
    TestBed.configureTestingModule({providers:[provideHttpClient(),provideHttpClientTesting(),
      {provide:ActivatedRoute,useValue:{}}]});
    tela = TestBed.runInInjectionContext(() => new OrcamentoComponent());
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('copia itens e ajustes aprovados da OS uma vez e prioriza a venda já preparada', () => {
    tela.modoPdv = true;
    tela.origemTipo = 'AVULSO';
    tela.origemId = 5;
    const api = tela['comercialService'];
    spyOn(api, 'contextoOs').and.returnValue(of({id: 5, nome_cliente: 'Empresa', status_atendimento: 3} as any));
    const item = {tipo_item: 'SERVICO', codigo_servico: 9, descricao: 'Instalação', quantidade: 2,
      valor_unitario: 50, valor_total: 90, valor_desconto: 10, percentual_desconto: 10};
    const orcamento = {status: 'APROVADO', itens: [item], desconto_financeiro: 5, acrescimo_financeiro: 2};
    spyOn(api, 'buscarOrcamentoPorOrigem').and.returnValue(of(orcamento as any));
    const venda = spyOn(api, 'buscarVendaPorOs').and.returnValue(of(null));
    tela['inicializarVendaOs']();
    expect(tela.itens.length).toBe(1);
    expect(tela.itens[0].desconto_definido).toBeTrue();
    expect(tela.totalComercialAtual).toBe(87);
    expect(tela.venda?.id_orcamento).toBeNull();
    tela.itens[0].quantidade = 4;
    expect(item.quantidade).toBe(2);
    venda.and.returnValue(of({id: 0, status: 'RASCUNHO', itens: [{...item, descricao: 'Rascunho'}]} as any));
    tela['inicializarVendaOs']();
    expect(tela.itens.map(i => i.descricao)).toEqual(['Rascunho']);
    venda.and.returnValue(of(null));
    orcamento.status = 'REJEITADO';
    tela['inicializarVendaOs']();
    expect(tela.itens.length).toBe(0);
  });

  it('permite reabrir orçamentos aprovados e rejeitados para edição', () => {
    for (const status of ['APROVADO', 'REJEITADO']) {
      tela.orcamento = {id: 10, status, origem_tipo: 'AVULSO'} as any;
      expect(tela.podeReabrirOrcamento).toBeTrue();
      expect(tela.orcamentoBloqueado).toBeTrue();
    }
  });

  it('cancelar a decisão ou tentar rejeitar OS sem justificativa não chama a API', () => {
    tela.orcamento = {id: 10, status: 'ABERTO', id_ordem_servico: 5} as any;
    const abrir = spyOn(TestBed.inject(MatDialog), 'open').and.returnValue({afterClosed: () => of(false)} as any);
    tela.confirmarDecisao('aprovar');
    tela.confirmarDecisao('rejeitar');
    abrir.and.returnValue({afterClosed: () => of(true)} as any);
    tela.confirmarDecisao('rejeitar');
    expect(abrir).toHaveBeenCalledTimes(3);
    expect(tela.processando).toBeFalse();
  });

  it('gera o laudo da OS com os dados da venda finalizada na aba aberta pela confirmação', async () => {
    tela.modoPdv = true;
    const venda = {id: 73, id_ordem_servico: 12, status: 'FINALIZADA', total_geral: 35,
      itens: [{descricao: 'Instalação', quantidade: 1, valor_unitario: 35}]} as any;
    const aba = {} as Window;
    spyOn(tela['pdfExportService'], 'abrirAbaPdf').and.returnValue(aba);
    const exportar = spyOn(tela['pdfExportService'], 'exportarComercial').and.resolveTo();
    spyOn(TestBed.inject(MatDialog), 'open').and.returnValue({beforeClosed: () => of(true)} as MatDialogRef<unknown>);
    spyOn(tela['comercialService'], 'executarVenda').and.returnValue(of(venda));
    const navegar = spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
    tela['enviarVendaPendente']({tipo: 'criar', chave: 'teste', dados: {itens: []}});
    http.expectOne(req => req.url.endsWith('/ordens-servico/buscar-por-id/12')).flush({
      id: 12, data_entrada: '2026-12-29T10:00:00', executores: '[]', nome_cliente: 'Cliente',
      laudo_tecnico: '<p>Diagnóstico</p>', solucao_problema: 'Resolvido', observacoes_cliente: 'Interno', total: 900
    });
    await new Promise(resolve => setTimeout(resolve, 0));
    const [fonte, pdf, destino] = exportar.calls.mostRecent().args;
    expect(destino).toBe(aba);
    expect(pdf.codigo).toBe(12);
    expect(pdf.ordem?.via).toBe('saida');
    expect(pdf.total).toBe(35);
    expect(pdf.itens).toEqual(venda.itens);
    expect(fonte?.textContent).toContain('Diagnóstico');
    expect(fonte?.textContent).not.toContain('Interno');
    expect(navegar).toHaveBeenCalledWith(['/ordens-servico/quadro'], {replaceUrl: true});
  });

  it('bloqueia rascunhos e gera o PDF confirmado antes de liberar o PDV', async () => {
    tela.modoPdv = true;
    tela['inicializarNovaVendaPdv']();
    http.expectOne(req => req.url.endsWith('/clientes/6')).flush(padrao);
    const exportar = spyOn(tela['pdfExportService'], 'exportarComercial').and.resolveTo();
    await tela.exportarPdf();
    expect(exportar).not.toHaveBeenCalled();
    const novo = spyOn(tela, 'novoPdv');
    spyOn(TestBed.inject(MatDialog), 'open').and.returnValue({beforeClosed: () => of(true)} as MatDialogRef<unknown>);
    spyOn(tela['comercialService'], 'executarVenda').and.returnValue(of({
      ...tela.venda!, id: 73, status: 'FINALIZADA', total_geral: 35
    }));
    tela['enviarVendaPendente']({tipo: 'criar', chave: 'teste', dados: {itens: []}});
    expect(exportar.calls.mostRecent().args[1]).toEqual(jasmine.objectContaining({codigo: 73, total: 35}));
    expect(novo).not.toHaveBeenCalled();
    await Promise.resolve();
    await Promise.resolve();
    expect(novo).toHaveBeenCalled();
  });

  it('abre um PDV limpo após confirmar e volta diretamente à lista', async () => {
    const navegar = spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
    tela.modoPdv = true;
    tela['inicializarNovaVendaPdv']();
    http.expectOne(req => req.url.endsWith('/clientes/6')).flush(padrao);
    tela.descontoFinanceiro = 5;
    tela.modalPagamentoVendaAberto = true;
    const modal = spyOn(TestBed.inject(MatDialog), 'open').and.returnValue({beforeClosed: () => of(false)} as MatDialogRef<unknown>);
    spyOn(tela['comercialService'], 'executarVenda').and.returnValue(of({
      ...tela.venda!, id: 42, status: 'FINALIZADA'
    }));
    tela['enviarVendaPendente']({tipo: 'aprovar', chave: 'teste', dados: {id_orcamento: 23}});
    await Promise.resolve();
    http.expectOne(req => req.url.endsWith('/clientes/6')).flush(padrao);
    expect(modal).toHaveBeenCalled();
    expect(navegar).toHaveBeenCalledWith(['/comercial/pdv'], {replaceUrl: true});
    expect(tela.venda?.id).toBe(0);
    expect(tela.somenteLeitura).toBeFalse();
    expect(tela.modalPagamentoVendaAberto).toBeFalse();
    expect(tela.descontoFinanceiro).toBe(0);
    tela.voltar();
    expect(navegar).toHaveBeenCalledWith(['/comercial/vendas/listar'], {replaceUrl: true});
  });

  it('lista todos os produtos e serviços após o oitavo resultado no PDV e no orçamento', () => {
    tela.produtos = Array.from({length: 38}, (_, i) => ({
      codigo: String(i + 1), nome: 'PORTA RETRATO ' + (i + 1), ativo: true,
      unidade_medida: 'UN', valor_venda: 10, estoque_atual: 1, estoque_minimo: 0
    }));
    tela.servicos = [{codigo: '000080', nome: 'Porta retrato personalizado', valor_padrao: 3, ativo: true}];
    for (const pdv of [true, false]) {
      tela.modoPdv = pdv;
      const itens = tela['buscarResultadosCatalogo']('porta retr');
      expect(itens.length).toBe(39);
      expect(itens[37].nome).toBe('PORTA RETRATO 38');
      expect(itens[38].tipo_item).toBe('SERVICO');
    }
  });

  it('busca pelo início do nome de produtos e serviços e preserva o código de barras', () => {
    tela.modoPdv = true;
    tela.produtos = [{codigo: '000001', nome: 'Papel branco', descricao: 'Branco', ativo: true,
      unidade_medida: 'UN', valor_venda: 5, estoque_atual: 4, estoque_minimo: 0, codigosAdicionais: ['78912345']}];
    tela.servicos = [{codigo: '000002', nome: 'Papel personalizado', valor_padrao: 3, ativo: true}];
    const buscar = (termo: string) => tela['buscarResultadosCatalogo'](termo).map(item => item.nome);
    expect(buscar(' PAP ')).toEqual(['Papel branco', 'Papel personalizado']);
    expect(buscar('apel')).toEqual([]);
    expect(buscar('branco')).toEqual([]);
    expect(buscar('78912345')).toEqual(['Papel branco']);
  });

  it('atualiza o cartão e recolhe a edição ao encontrar o cliente', () => {
    tela.modoPdv = true;
    tela.editarCliente();
    tela.nomeEmEdicao = 'Maria';
    spyOn(tela['toastService'], 'success');
    tela.buscarCliente();
    http.expectOne(req => req.url.endsWith('/clientes/buscar?termo=Maria'))
      .flush([{id: 17, nome: 'Maria Silva', documento: '12345678901'}]);
    expect(tela.clienteNomeExibicao).toBe('MARIA SILVA');
    expect(tela.codigoCliente).toBe(17);
    expect(tela.editandoCliente).toBeFalse();
    tela.clienteNome = 'João';
    tela.aoAlterarIdentificacaoCliente(true);
    expect(tela.clienteDocumento).toBe('');
  });

  it('descarta alterações ao cancelar e aplica ao concluir', () => {
    tela.modoPdv = true;
    tela.clienteNome = 'Consumidor final';
    tela.editarCliente();
    tela.nomeEmEdicao = 'João';
    tela.encerrarEdicaoCliente();
    expect(tela.clienteNome).toBe('CONSUMIDOR FINAL');
    tela.editarCliente();
    expect(tela.nomeEmEdicao).toBe('CONSUMIDOR FINAL');
    tela.nomeEmEdicao = 'Maria';
    tela.concluirCliente();
    expect(tela.clienteNome).toBe('MARIA');
  });

  it('seleciona o novo cliente pelo documento e mantém o carrinho', () => {
    tela.modoPdv = true;
    tela.clienteNome = 'Consumidor final';
    tela.editarCliente();
    const itens = tela.itens;
    spyOn(TestBed.inject(MatDialog), 'open').and.returnValue({
      afterClosed: () => of({documento: '12345678901', tipo: 'f'})
    } as MatDialogRef<unknown>);
    tela.cadastrarCliente();
    http.expectOne(req => req.url.endsWith('/clientes/buscar-por-documento?documento=12345678901&tipoPessoa=f'))
      .flush({id: 22, nome: 'Ana', documento: '12345678901'});
    expect(tela.clienteNome).toBe('ANA');
    expect(tela.codigoCliente).toBe(22);
    expect(tela.itens).toBe(itens);
  });

  it('une o endereço do PDF com vírgulas e ignora campos vazios', () => {
    Object.assign(tela, {endereco: 'Rua A', numero: 42, complemento: ' ', cidade: 'São Paulo', uf: 'SP', cep: '01001-000'});
    expect(tela['dadosPdf']().cliente.endereco).toBe('Rua A, 42, São Paulo, SP, CEP 01001-000');
  });

  it('agrupa pagamentos do PDF pelo valor líquido sem somar o troco', () => {
    tela.modoPdv = true;
    tela['inicializarNovaVendaPdv']();
    http.expectOne(req => req.url.endsWith('/clientes/6')).flush(padrao);
    tela.somenteLeitura = true;
    Object.assign(tela.venda!, {status: 'FINALIZADA', total_geral: 28, total_desconto: 2, pagamentos: [
      {forma_pagamento: 'PIX', valor_pago: 10},
      {forma_pagamento: 'PIX', valor_pago: 8},
      {forma_pagamento: 'DINHEIRO', valor_pago: 10, troco: 5}
    ]});
    const dados = tela['dadosPdf']();
    expect(dados.desconto).toBe(2);
    expect(dados.total).toBe(28);
    expect(dados.pagamentos).toEqual([{forma: 'PIX', valor: 18}, {forma: 'Dinheiro', valor: 10}]);
  });

  it('retorna ao quadro somente após a confirmação da venda da OS', () => {
    const navegar = spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
    spyOn(tela['toastService'], 'success');
    spyOn(TestBed.inject(MatDialog), 'open').and.returnValue({beforeClosed: () => of(false)} as MatDialogRef<unknown>);
    tela.vendaPendente = { tipo: 'criar', chave: 'teste', dados: { id_ordem_servico: 5, itens: [] } };
    tela.repetirVendaPendente();
    const salvar = http.expectOne(req => req.method === 'POST' && req.url.endsWith('/vendas/criar'));
    expect(navegar).not.toHaveBeenCalled();
    salvar.flush({ id: 12, id_ordem_servico: 5, status: 'FINALIZADA' });
    expect(navegar).toHaveBeenCalledOnceWith(['/ordens-servico/quadro'], { replaceUrl: true });
  });

  it('volta à lista de vendas somente após confirmar a edição', () => {
    const navegar = spyOn(TestBed.inject(Router), 'navigate').and.resolveTo(true);
    spyOn(tela['toastService'], 'success');
    tela.vendaPendente = { tipo: 'editar', chave: 'teste', dados: { id_venda: 12, itens: [] } };
    tela.repetirVendaPendente();
    const salvar = http.expectOne(req => req.method === 'PUT' && req.url.endsWith('/vendas/atualizar'));
    expect(navegar).not.toHaveBeenCalled();
    salvar.flush({ id: 12, id_ordem_servico: 5, status: 'FINALIZADA' });
    expect(navegar).toHaveBeenCalledOnceWith(['/comercial/vendas/listar'], { replaceUrl: true });
  });

  it('busca pelo código no PDV e limpa o código ao trocar o cliente', () => {
    tela.modoPdv = true;
    tela['inicializarNovaVendaPdv']();
    expect(tela.clienteNomeExibicao).toBe('CONSUMIDOR FINAL');
    http.expectOne(req=>req.url.endsWith('/clientes/6')).flush(padrao);
    expect(tela.codigoCliente).toBe(6);
    tela.clienteNome = 'Outro cliente';
    tela.aoAlterarIdentificacaoCliente();
    expect(tela.codigoCliente).toBeNull();
  });

  it('identifica o orçamento sem documento e ignora respostas atrasadas', () => {
    tela.clienteNome = 'CONSUMIDOR FINAL';
    tela['carregarDadosComplementaresCliente']();
    http.expectOne(req=>req.url.endsWith('/clientes/6')).flush(padrao);
    expect(tela.codigoCliente).toBe(6);
    tela['limparDadosComplementaresCliente']();
    tela['carregarDadosComplementaresCliente']();
    tela.clienteNome = 'Outro cliente';
    http.expectOne(req=>req.url.endsWith('/clientes/6')).flush(padrao);
    expect(tela.codigoCliente).toBeNull();
  });
});

it('posiciona o lápis no canto superior direito do cartão do cliente', () => {
  TestBed.configureTestingModule({providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(), provideEnvironmentNgxMask(), provideNativeDateAdapter(), provideNoopAnimations()]});
  spyOn(OrcamentoComponent.prototype, 'ngOnInit');
  const fixture = TestBed.createComponent(OrcamentoComponent);
  const tela = fixture.componentInstance;
  tela.modoPdv = true;
  tela['inicializarNovaVendaPdv']();
  TestBed.inject(HttpTestingController).expectOne(req => req.url.endsWith('/clientes/6')).flush({id: 6, nome: 'CONSUMIDOR FINAL'});
  fixture.detectChanges();
  const cartao = fixture.nativeElement.querySelector('.summary-card--cliente');
  const editar = spyOn(tela, 'editarCliente');
  cartao.click();
  cartao.querySelector('strong').click();
  expect(editar).not.toHaveBeenCalled();
  cartao.querySelector('.fa-pen').click();
  expect(editar).toHaveBeenCalledTimes(1);
  for (const largura of [750, 320]) {
    cartao.style.width = largura + 'px';
    const caixa = cartao.getBoundingClientRect();
    const lapis = cartao.querySelector('.fa-pen').getBoundingClientRect();
    expect(caixa.right - lapis.right).toBeCloseTo(17, 0);
    expect(lapis.top - caixa.top).toBeCloseTo(17, 0);
  }
});

it('confirma quantidade, agrupa, edita e remove pelo ×', async () => {
  TestBed.configureTestingModule({providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(), provideEnvironmentNgxMask(), provideNativeDateAdapter(), provideNoopAnimations()]});
  spyOn(OrcamentoComponent.prototype, 'ngOnInit');
  const fixture = TestBed.createComponent(OrcamentoComponent);
  const tela = fixture.componentInstance;
  tela.modoPdv = true;
  tela['inicializarNovaVendaPdv']();
  TestBed.inject(HttpTestingController).expectOne(req => req.url.endsWith('/clientes/6')).flush({id: 6, nome: 'CONSUMIDOR FINAL'});
  fixture.detectChanges();
  const produto = {tipo_item: 'PRODUTO' as const, nome: 'Caneta', codigo: '009', valor: 5};
  const estabilizar = async () => {
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  };
  for (const qtd of [2, 3]) {
    tela.selecionarResultadoCatalogo(produto);
    await estabilizar();
    const campo = document.querySelector<HTMLInputElement>('#quantidadeItem')!;
    campo.value = String(qtd);
    campo.dispatchEvent(new Event('input'));
    await estabilizar();
    expect(tela.itens.length).toBe(qtd === 2 ? 0 : 1);
    document.querySelector<HTMLButtonElement>('.modal-item [type=submit]')!.click();
    await estabilizar();
  }
  expect(tela.itens.length).toBe(1);
  expect(tela.itens[0].quantidade).toBe(5);
  for (const salvar of [false, true]) {
    fixture.nativeElement.querySelector('.nome-item').click();
    await estabilizar();
    const campo = document.querySelector<HTMLInputElement>('#quantidadeItem')!;
    campo.value = '3';
    campo.dispatchEvent(new Event('input'));
    await estabilizar();
    TestBed.inject(MatDialog).openDialogs[0].close(salvar);
    await estabilizar();
    expect(tela.itens[0].valor_total).toBe(salvar ? 15 : 25);
  }
  expect(getComputedStyle(fixture.nativeElement.querySelector('.excluir-item')).color).toBe('rgb(204, 23, 23)');
  fixture.nativeElement.querySelector('.excluir-item').click();
  expect(tela.itens.length).toBe(0);
});

it('só limpa o carrinho ao confirmar no modal', async () => {
  TestBed.configureTestingModule({providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(), provideEnvironmentNgxMask(), provideNativeDateAdapter(), provideNoopAnimations()]});
  spyOn(OrcamentoComponent.prototype, 'ngOnInit');
  const fixture = TestBed.createComponent(OrcamentoComponent);
  const tela = fixture.componentInstance;
  tela.modoPdv = true;
  tela.itens = [{chave: '1', tipo_item: 'PRODUTO', descricao: 'Papel', quantidade: 2,
    valor_unitario: 5, percentual_desconto: 0, valor_desconto: 0, valor_total: 10, ordem: 1}];
  fixture.detectChanges();
  for (const confirmar of [false, true]) {
    tela.limparCarrinho();
    fixture.detectChanges();
    await fixture.whenStable();
    expect(document.querySelector('#avisoLimpar')?.textContent).toContain('irreversível');
    expect(tela.subtotalItens).toBe(10);
    document.querySelector<HTMLButtonElement>(confirmar ? '.modal-item .btn-danger' : '#cancelarLimpeza')!.click();
    await fixture.whenStable();
    expect(tela.subtotalItens).toBe(confirmar ? 0 : 10);
  }
});

it('rejeita orçamento da OS sem itens somente após justificar e confirmar no modal', async () => {
  TestBed.configureTestingModule({providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(), provideEnvironmentNgxMask(), provideNativeDateAdapter(), provideNoopAnimations()]});
  spyOn(OrcamentoComponent.prototype, 'ngOnInit');
  const fixture = TestBed.createComponent(OrcamentoComponent);
  const tela = fixture.componentInstance;
  tela.orcamento = {id: 31, id_ordem_servico: 5, status: 'ABERTO', origem_tipo: 'AVULSO', itens: []} as any;
  const rejeitar = spyOn(tela['comercialService'], 'rejeitarOrcamento').and.returnValue(of({...tela.orcamento, status: 'REJEITADO'} as any));
  spyOn<any>(tela, 'carregarDadosComplementaresCliente');
  const atualizar = async () => { fixture.detectChanges(); await fixture.whenStable(); fixture.detectChanges(); };
  await atualizar();
  fixture.nativeElement.querySelector('.pdv-budget-actions .btn-danger').click();
  await atualizar();
  const confirmar = document.querySelector<HTMLButtonElement>('.modal-item .btn-primary')!;
  expect(confirmar.disabled).toBeTrue();
  const campo = document.querySelector<HTMLTextAreaElement>('#justificativa')!;
  campo.value = 'Cliente desistiu';
  campo.dispatchEvent(new Event('input'));
  await atualizar();
  expect(rejeitar).not.toHaveBeenCalled();
  confirmar.click();
  await atualizar();
  expect(rejeitar).toHaveBeenCalledWith({id_orcamento: 31, motivo: 'Cliente desistiu'});
  expect(fixture.nativeElement.querySelector('.toolbar-actions').textContent).toContain('Reabrir e editar');
});
