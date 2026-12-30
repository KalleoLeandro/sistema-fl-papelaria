import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { OrcamentoComponent } from './orcamento.component';
import { NEVER } from 'rxjs';

describe('Clonar venda em orçamento', () => {
  it('abre sem gravar e envia apenas o orçamento editado ao salvar', () => {
    const navigate = jasmine.createSpy();
    TestBed.configureTestingModule({ providers: [
      provideHttpClient(), provideHttpClientTesting(),
      { provide: Router, useValue: { navigate, events: NEVER } },
      { provide: ActivatedRoute, useValue: { snapshot: {
        data: { cadastroOrcamento: true }, paramMap: convertToParamMap({}),
        queryParamMap: convertToParamMap({ vendaId: 5 })
      } } }
    ] });
    const tela = TestBed.runInInjectionContext(() => new OrcamentoComponent());
    const http = TestBed.inject(HttpTestingController);
    tela.ngOnInit();
    http.expectOne(r => r.url.endsWith('/vendas/buscar-por-id/5')).flush({
      id: 5, id_ordem_servico: 35, id_orcamento: 7, cliente_nome: 'Ana',
      total_desconto: 3, total_acrescimo: 0, subtotal: 20, total_geral: 17,
      pagamentos: [{ forma_pagamento: 'PIX', valor_pago: 17 }],
      itens: [{ id: 42, tipo_item: 'PRODUTO', id_produto: 1, descricao: 'Papel',
        quantidade: 2, valor_unitario: 10, valor_desconto: 2, valor_total: 18 }]
    });
    http.expectNone(r => r.method !== 'GET');
    expect(tela.ehOrcamentoOs).toBeFalse();
    expect(tela.podeExportarPdf).toBeFalse();
    expect(tela.descontoFinanceiro).toBe(1);
    expect(tela.itens[0].id).toBeUndefined();
    tela.itens[0].quantidade = 3;
    tela.salvarOrcamento();
    const salvar = http.expectOne(r => r.method === 'POST' && r.url.endsWith('/orcamentos/criar-com-itens'));
    expect(salvar.request.body.itens[0].quantidade).toBe(3);
    expect(salvar.request.body.pagamentos).toBeUndefined();
    expect(salvar.request.body.id_orcamento).toBe(0);
    salvar.flush({ ...tela.orcamento, id: 9 });
    expect(navigate).toHaveBeenCalledWith(['/comercial/orcamentos/editar', 9], { replaceUrl: true });
  });
});
