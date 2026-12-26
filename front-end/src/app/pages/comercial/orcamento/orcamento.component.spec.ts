import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, Router } from '@angular/router';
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
