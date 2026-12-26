import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute } from '@angular/router';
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
