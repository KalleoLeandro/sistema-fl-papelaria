import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute } from '@angular/router';
import { MAT_DIALOG_DATA, MatDialog, MatDialogRef } from '@angular/material/dialog';
import { Subject, of } from 'rxjs';
import { CadastroCriado, CadastroRapidoComponent } from './cadastro-rapido.component';
import { OrcamentoComponent } from './orcamento.component';

describe('Cadastro durante a venda ou orçamento', () => {
  it('alterna o formulário pelo seletor de tipo sem perder o nome', async () => {
    TestBed.configureTestingModule({ providers: [
      provideHttpClient(), provideHttpClientTesting(),
      { provide: MAT_DIALOG_DATA, useValue: { pesquisa: 'Papel' } },
      { provide: MatDialogRef, useValue: { id: 'cadastro' } }
    ] });
    const fixture = TestBed.createComponent(CadastroRapidoComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    const modal = fixture.nativeElement;
    const radios = modal.querySelectorAll('input[type=radio][name=tipoCadastro]');
    expect(radios[0].checked).toBeTrue();
    radios[1].click();
    fixture.detectChanges();
    expect(modal.querySelector('app-codigos-produto')).toBeNull();
    expect(modal.querySelector('textarea')).toBeTruthy();
    radios[0].click();
    fixture.detectChanges();
    expect(modal.querySelector('app-codigos-produto')).toBeTruthy();
    expect(fixture.componentInstance.nome).toBe('Papel');
  });

  it('avisa sobre caixa pendente e só libera o pagamento depois da regularização', () => {
    const open = jasmine.createSpy('open');
    TestBed.configureTestingModule({ providers: [
      provideHttpClient(), provideHttpClientTesting(),
      { provide: ActivatedRoute, useValue: {} },
      { provide: MatDialog, useValue: { open } }
    ] });
    const tela = TestBed.runInInjectionContext(() => new OrcamentoComponent());
    const http = TestBed.inject(HttpTestingController);
    const verificar = () => {
      tela['verificarCaixaAntesDoPagamento']();
      return http.expectOne(req => req.url.endsWith('/caixa/validar-pendencias'));
    };
    verificar().flush({ message: 'Caixa pendente. Finalize o caixa de 28/12/2026 antes de realizar uma nova venda.' },
      { status: 409, statusText: 'Conflict' });
    expect(open.calls.mostRecent().args[1].data).toContain('28/12/2026');
    expect(tela.modalPagamentoVendaAberto).toBeFalse();
    expect(tela.processando).toBeFalse();
    verificar().flush(null);
    expect(tela.modalPagamentoVendaAberto).toBeTrue();
    tela.fecharModalPagamentoVenda();
  });

  it('reinicia o fechamento com o total em dinheiro a cada abertura', () => {
    TestBed.configureTestingModule({ providers: [
      provideHttpClient(), provideHttpClientTesting(),
      { provide: ActivatedRoute, useValue: {} }
    ] });
    const tela = TestBed.runInInjectionContext(() => new OrcamentoComponent());
    spyOnProperty(tela, 'totalComercialAtual').and.returnValue(85);
    tela.abrirModalPagamentoVenda();
    expect(tela.pagamentosEdicao.map(p => p.forma_pagamento)).toEqual(
      ['DINHEIRO', 'PIX', 'CARTAO_DEBITO', 'CARTAO_CREDITO', 'BOLETO']);
    tela.pagamentosEdicao[1].valor_informado = 30;
    tela.fecharModalPagamentoVenda();
    tela.abrirModalPagamentoVenda();
    expect(tela.pagamentosEdicao.map(p => p.valor_informado)).toEqual([85, 0, 0, 0, 0]);
    expect(tela.saldoPagamento).toBe(0);
    tela.fecharModalPagamentoVenda();
  });

  for (const tipo of ['PRODUTO', 'SERVICO'] as const) {
    it('seleciona ' + tipo + ' sem incluir no carrinho até confirmação', () => {
      const retorno = new Subject<CadastroCriado>();
      TestBed.configureTestingModule({ providers: [
        provideHttpClient(), provideHttpClientTesting(),
        { provide: ActivatedRoute, useValue: {} },
        { provide: MatDialog, useValue: { open: (_: unknown, config: {data: {item?: {quantidade: number}}}) => {
          if (!config.data.item) return {afterClosed: () => retorno};
          config.data.item.quantidade = 2;
          return {afterClosed: () => of(true)};
        } } },
        { provide: MAT_DIALOG_DATA, useValue: {pesquisa: 'Papel'} },
        { provide: MatDialogRef, useValue: {close: (item: CadastroCriado) => retorno.next(item)} }
      ] });
      const tela = TestBed.runInInjectionContext(() => new OrcamentoComponent());
      tela.modoPdv = tipo === 'PRODUTO';
      tela.selecionarResultadoCatalogo({tipo_item: 'SERVICO', codigo:'000001', nome:'Papel', valor:10});

      tela.cadastrarItem();
      const cadastro = TestBed.runInInjectionContext(() => new CadastroRapidoComponent());
      cadastro.produto = tipo === 'PRODUTO';
      cadastro.valor = 15;
      cadastro.estoque = 3;
      cadastro.salvar();
      cadastro.salvar();
      const http = TestBed.inject(HttpTestingController);
      const caminho = tipo === 'PRODUTO' ? '/produtos/cadastrar' : '/servicos/cadastrar';
      http.expectOne(req => req.method === 'POST' && req.url.endsWith(caminho)).flush(12);
      http.verify();
      expect(tela.itens.length).toBe(1);
      expect(tela.catalogoPesquisa).toBe('Papel');
      expect(tela.resultadosCatalogo.length).toBe(1);
      const item = tela.resultadosCatalogo[0];
      expect(item.codigo).toBe('000012');
      expect(item.tipo_item).toBe(tipo);
      tela.selecionarResultadoCatalogo(item);
      expect(tela.itens[1].valor_total).toBe(30);
    });
  }
});
