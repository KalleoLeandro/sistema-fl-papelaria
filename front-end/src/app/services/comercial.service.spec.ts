import { HttpErrorResponse } from '@angular/common/http';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { AtualizarOrcamentoPayload, ComercialService, CriarVendaPayload } from './comercial.service';

describe('ComercialService', () => {
  let service: ComercialService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });

    service = TestBed.inject(ComercialService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('executa os endpoints de orcamentos com credentials', () => {
    const atualizarPayload: AtualizarOrcamentoPayload = {
      id_orcamento: 7,
      cliente_nome: 'Maria',
      itens: []
    };

    service.buscarOrcamentoPorOrigem('PDV', 10).subscribe();
    let request = httpMock.expectOne('/api/orcamentos/buscar-por-origem?origemTipo=PDV&origemId=10');
    expect(request.request.method).toBe('GET');
    expect(request.request.withCredentials).toBeTrue();
    request.flush({});

    service.buscarOrcamentoPorId(3).subscribe();
    request = httpMock.expectOne('/api/orcamentos/buscar-por-id/3');
    expect(request.request.method).toBe('GET');
    request.flush({});

    service.listarOrcamentos(2, 15, 'Joao Silva', 'PDV').subscribe();
    request = httpMock.expectOne('/api/orcamentos/listar?page=2&limit=15&pesquisa=Joao%20Silva&origemTipo=PDV');
    expect(request.request.method).toBe('GET');
    request.flush({ data: [], total: 0 });

    service.criarOrcamentoPdv({ cliente_nome: 'Cliente' }).subscribe();
    request = httpMock.expectOne('/api/orcamentos/criar-pdv');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ cliente_nome: 'Cliente' });
    request.flush({});

    service.criarOrcamento({ origem_tipo: 'AVULSO', origem_id: 4 }).subscribe();
    request = httpMock.expectOne('/api/orcamentos/criar');
    expect(request.request.method).toBe('POST');
    request.flush({});

    service.atualizarItens(atualizarPayload).subscribe();
    request = httpMock.expectOne('/api/orcamentos/atualizar-itens');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual(atualizarPayload);
    request.flush({});

    service.rejeitarOrcamento({ id_orcamento: 7, motivo: 'duplicado' }).subscribe();
    request = httpMock.expectOne('/api/orcamentos/rejeitar');
    expect(request.request.method).toBe('PUT');
    request.flush({});

    service.reabrirOrcamento({ id_orcamento: 7 }).subscribe();
    request = httpMock.expectOne('/api/orcamentos/reabrir');
    expect(request.request.method).toBe('PUT');
    request.flush({});
  });

  it('executa os endpoints de vendas, clientes e caixa', () => {
    const vendaPayload: CriarVendaPayload = {
      origem_tipo: 'PDV',
      cliente_nome: 'Joao',
      forma_pagamento: 'PIX',
      pagamentos: [{ forma_pagamento: 'PIX', valor_pago: 50 }],
      itens: []
    };

    service.aprovarOrcamento({ id_orcamento: 5, forma_pagamento: 'PIX' }).subscribe();
    let request = httpMock.expectOne('/api/vendas/aprovar-orcamento');
    expect(request.request.method).toBe('POST');
    request.flush({});

    service.buscarVendaPorId(12).subscribe();
    request = httpMock.expectOne('/api/vendas/buscar-por-id/12');
    expect(request.request.method).toBe('GET');
    request.flush({});

    service.buscarClientePorDocumento('111.222.333-44').subscribe();
    request = httpMock.expectOne('/api/clientes/buscar-por-documento?documento=111.222.333-44');
    expect(request.request.method).toBe('GET');
    request.flush(null);

    service.buscarCliente('Maria Silva').subscribe();
    request = httpMock.expectOne('/api/clientes/buscar?termo=Maria%20Silva');
    expect(request.request.method).toBe('GET');
    request.flush([]);

    service.atualizarVenda({ id_venda: 12, itens: [], forma_pagamento: 'DINHEIRO' }).subscribe();
    request = httpMock.expectOne('/api/vendas/atualizar');
    expect(request.request.method).toBe('PUT');
    request.flush({});

    service.criarVenda(vendaPayload).subscribe();
    request = httpMock.expectOne('/api/vendas/criar');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(vendaPayload);
    request.flush({});

    service.listarVendas(1, 20, 'Consumidor final').subscribe();
    request = httpMock.expectOne('/api/vendas/listar?page=1&limit=20&pesquisa=Consumidor%20final');
    expect(request.request.method).toBe('GET');
    request.flush({ data: [], total: 0 });

    service.buscarResumoCaixaDia().subscribe();
    request = httpMock.expectOne('/api/caixa/resumo-dia');
    expect(request.request.method).toBe('GET');
    request.flush({ data_referencia: '2026-04-06', resumo: [], fechamentos: [] });

    service.fecharCaixa({ data_referencia: '2026-04-06', valor_informado: 100, observacoes: 'ok' }).subscribe();
    request = httpMock.expectOne('/api/caixa/fechar');
    expect(request.request.method).toBe('POST');
    request.flush({});
  });

  it('formata datas e propaga erros da API', () => {
    expect(service.formatarData(null)).toBeNull();
    expect(service.formatarData(undefined)).toBeNull();
    expect(service.formatarData('data quebrada')).toBeNull();
    expect(service.formatarData('2026-04-06T12:00:00')).toBe('06/04/2026');

    let capturedError: HttpErrorResponse | undefined;
    service.buscarVendaPorId(99).subscribe({
      error: (error) => capturedError = error
    });

    const request = httpMock.expectOne('/api/vendas/buscar-por-id/99');
    request.flush({ message: 'falha' }, { status: 500, statusText: 'Server Error' });

    expect(capturedError?.status).toBe(500);
  });
});
