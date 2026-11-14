import { HttpErrorResponse } from '@angular/common/http';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { NotificacaoService } from './notificacao.service';

describe('NotificacaoService', () => {
  let service: NotificacaoService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });

    service = TestBed.inject(NotificacaoService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('executa endpoints de notificacoes com credentials', () => {
    service.listar().subscribe();
    let request = httpMock.expectOne('/api/notificacoes?limit=20');
    expect(request.request.method).toBe('GET');
    expect(request.request.withCredentials).toBeTrue();
    request.flush([]);

    service.listar(5).subscribe();
    request = httpMock.expectOne('/api/notificacoes?limit=5');
    expect(request.request.method).toBe('GET');
    request.flush([]);

    service.contarNaoLidas().subscribe();
    request = httpMock.expectOne('/api/notificacoes/nao-lidas/quantidade');
    expect(request.request.method).toBe('GET');
    request.flush({ quantidade: 2 });

    service.marcarComoLida('not-1').subscribe();
    request = httpMock.expectOne('/api/notificacoes/not-1/ler');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toBeNull();
    request.flush(null);

    service.marcarTodasComoLidas().subscribe();
    request = httpMock.expectOne('/api/notificacoes/ler-todas');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toBeNull();
    request.flush(null);
  });

  it('propaga erros da API', () => {
    let capturedError: HttpErrorResponse | undefined;

    service.listar(1).subscribe({
      error: (error) => capturedError = error
    });

    const request = httpMock.expectOne('/api/notificacoes?limit=1');
    request.flush({ message: 'falha' }, { status: 503, statusText: 'Unavailable' });

    expect(capturedError?.status).toBe(503);
  });
});
