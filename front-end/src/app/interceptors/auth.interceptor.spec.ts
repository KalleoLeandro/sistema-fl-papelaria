import { HttpClient, HttpContext, HttpErrorResponse, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of, throwError } from 'rxjs';

import { LoginService } from '@services/login.service';

import { authInterceptor, PRESERVAR_SESSAO_NA_FALHA } from './auth.interceptor';

describe('authInterceptor', () => {
  let httpClient: HttpClient;
  let httpMock: HttpTestingController;
  let loginServiceSpy: jasmine.SpyObj<LoginService>;
  let routerSpy: jasmine.SpyObj<Router>;

  beforeEach(() => {
    loginServiceSpy = jasmine.createSpyObj<LoginService>('LoginService', [
      'refreshToken',
      'clearSessionMetadata',
      'isAuthenticationError',
    ]);
    routerSpy = jasmine.createSpyObj<Router>('Router', ['navigate']);
    routerSpy.navigate.and.resolveTo(true);

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: LoginService, useValue: loginServiceSpy },
        { provide: Router, useValue: routerSpy },
      ],
    });

    httpClient = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('deve adicionar withCredentials em chamadas internas', () => {
    httpClient.get('/api/dashboard/retornar-lucro-mes').subscribe();

    const request = httpMock.expectOne('/api/dashboard/retornar-lucro-mes');
    expect(request.request.withCredentials).toBeTrue();
    request.flush({});
  });

  it('nao deve alterar chamadas externas', () => {
    httpClient.get('https://exemplo.com/recurso').subscribe();

    const request = httpMock.expectOne('https://exemplo.com/recurso');
    expect(request.request.withCredentials).toBeFalse();
    request.flush({});
  });

  it('deve tentar refresh e repetir a requisicao quando receber 401', () => {
    loginServiceSpy.refreshToken.and.returnValue(of({ status: 200 }));

    httpClient.get('/api/empresa/listar').subscribe((response) => {
      expect(response).toEqual({ ok: true });
    });

    const primeiraTentativa = httpMock.expectOne('/api/empresa/listar');
    primeiraTentativa.flush('unauthorized', { status: 401, statusText: 'Unauthorized' });

    expect(loginServiceSpy.refreshToken).toHaveBeenCalled();

    const segundaTentativa = httpMock.expectOne('/api/empresa/listar');
    expect(segundaTentativa.request.withCredentials).toBeTrue();
    segundaTentativa.flush({ ok: true });
  });

  it('deve limpar sessao e redirecionar para login quando o refresh falhar', () => {
    loginServiceSpy.refreshToken.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 401, statusText: 'Unauthorized' }))
    );
    loginServiceSpy.isAuthenticationError.and.returnValue(true);

    httpClient.get('/api/empresa/listar').subscribe({
      next: () => fail('A chamada deveria falhar'),
      error: (error: HttpErrorResponse) => {
        expect(error.status).toBe(401);
      },
    });

    const request = httpMock.expectOne('/api/empresa/listar');
    request.flush('unauthorized', { status: 401, statusText: 'Unauthorized' });

    expect(loginServiceSpy.clearSessionMetadata).toHaveBeenCalled();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('nao deve limpar sessao quando o refresh falhar por erro nao autenticado', () => {
    loginServiceSpy.refreshToken.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 500, statusText: 'Internal Server Error' }))
    );
    loginServiceSpy.isAuthenticationError.and.returnValue(false);

    httpClient.get('/api/empresa/listar').subscribe({
      next: () => fail('A chamada deveria falhar'),
      error: (error: HttpErrorResponse) => {
        expect(error.status).toBe(500);
      },
    });

    const request = httpMock.expectOne('/api/empresa/listar');
    request.flush('unauthorized', { status: 401, statusText: 'Unauthorized' });

    expect(loginServiceSpy.clearSessionMetadata).not.toHaveBeenCalled();
    expect(routerSpy.navigate).not.toHaveBeenCalled();
  });

  it('nao deve tentar refresh em rotas de autenticacao', () => {
    httpClient.post('/api/login/validar-token', {}).subscribe({
      next: () => fail('A chamada deveria falhar'),
      error: (error: HttpErrorResponse) => {
        expect(error.status).toBe(401);
      },
    });

    const request = httpMock.expectOne('/api/login/validar-token');
    request.flush('unauthorized', { status: 401, statusText: 'Unauthorized' });

    expect(loginServiceSpy.refreshToken).not.toHaveBeenCalled();
  });

  it('preserva a sessao se o endpoint continuar retornando 401 apos refresh bem-sucedido', () => {
    loginServiceSpy.refreshToken.and.returnValue(of({ status: 200 }));
    loginServiceSpy.isAuthenticationError.and.returnValue(true);
    const url = '/api/dashboard/tma-os';
    const erro = jasmine.createSpy('erro');
    httpClient.get(url).subscribe({ error: erro });
    httpMock.expectOne(url).flush(null, { status: 401, statusText: 'Unauthorized' });
    httpMock.expectOne(url).flush(null, { status: 401, statusText: 'Unauthorized' });
    expect(erro).toHaveBeenCalledOnceWith(jasmine.objectContaining({ status: 401 }));
    expect(loginServiceSpy.clearSessionMetadata).not.toHaveBeenCalled();
    expect(routerSpy.navigate).not.toHaveBeenCalled();
  });

  it('deixa o TMA indisponivel sem redirecionar quando o refresh e rejeitado', () => {
    loginServiceSpy.refreshToken.and.returnValue(throwError(() => new HttpErrorResponse({ status: 401 })));
    loginServiceSpy.isAuthenticationError.and.returnValue(true);
    const url = '/api/dashboard/tma-os';
    const erro = jasmine.createSpy('erro');
    httpClient.get(url, { context: new HttpContext().set(PRESERVAR_SESSAO_NA_FALHA, true) })
      .subscribe({ error: erro });
    httpMock.expectOne(url).flush(null, { status: 401, statusText: 'Unauthorized' });
    expect(erro).toHaveBeenCalledOnceWith(jasmine.objectContaining({ status: 401 }));
    expect(loginServiceSpy.clearSessionMetadata).not.toHaveBeenCalled();
    expect(routerSpy.navigate).not.toHaveBeenCalled();
  });
});
