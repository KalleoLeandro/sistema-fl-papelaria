import { HttpClient, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { TemaSistemaService, padrao } from '@services/tema-sistema.service';
import { TemasComponent } from './temas.component';

describe('Tema global', () => {
  let temas: TemaSistemaService;
  let http: HttpTestingController;
  const raiz = document.documentElement;
  let anterior: string | null;
  let titulo: string;

  beforeEach(() => {
    TestBed.configureTestingModule({providers: [provideHttpClient(), provideHttpClientTesting()]});
    temas = TestBed.inject(TemaSistemaService);
    http = TestBed.inject(HttpTestingController);
    anterior = raiz.getAttribute('data-tema');
    titulo = document.title;
  });

  afterEach(() => {
    document.getElementById('tema-sistema')?.remove();
    document.title = titulo;
    if (anterior === null) raiz.removeAttribute('data-tema');
    else raiz.setAttribute('data-tema', anterior);
    http.verify();
  });

  it('carrega a identidade do login e respeita o modo selecionado', async () => {
    const leitura = temas.carregar(TestBed.inject(HttpClient));
    http.expectOne({method: 'GET', url: temas.url}).flush({
      ...padrao, titulo: 'Loja', claro: {texto: '#213141'}, escuro: {texto: '#fafafa'}
    });
    await leitura;
    expect(document.title).toBe('Loja');
    raiz.dataset['tema'] = 'claro';
    expect(getComputedStyle(document.body).color).toBe('rgb(33, 49, 65)');
    raiz.dataset['tema'] = 'escuro';
    expect(getComputedStyle(document.body).color).toBe('rgb(250, 250, 250)');
  });

  it('mantém a prévia local até salvar e permite cancelar ou restaurar', async () => {
    const fixture = TestBed.createComponent(TemasComponent);
    const tela = fixture.componentInstance;
    tela.modo = 'claro';
    fixture.detectChanges();
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelectorAll('input[type=color]').length).toBe(21);
    tela.alterar('botao', '#006644');
    tela.cancelar();
    expect(tela.alterado).toBeFalse();
    tela.alterar('botao', '#006644');
    tela.form.tituloPdf = 'Loja Centro';
    tela.salvar();
    const req = http.expectOne({method: 'PUT', url: temas.url});
    expect(req.request.body.escuro).toEqual({});
    expect(temas.atual().claro.botao).toBeUndefined();
    req.flush(null);
    expect(temas.atual().tituloPdf).toBe('Loja Centro');
    expect(temas.atual().claro.botao).toBe('#006644');
    tela.restaurar();
    expect(tela.form).toEqual(padrao);
    expect(temas.atual().claro.botao).toBe('#006644');
  });

  it('não grava sobre uma configuração que falhou ao carregar', async () => {
    const leitura = temas.carregar(TestBed.inject(HttpClient));
    http.expectOne(temas.url).flush(null, {status: 503, statusText: 'Unavailable'});
    await leitura;
    const tela = TestBed.createComponent(TemasComponent).componentInstance;
    tela.form.titulo = 'Teste';
    tela.salvar();
    http.expectNone(temas.url);
  });
});
