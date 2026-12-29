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
