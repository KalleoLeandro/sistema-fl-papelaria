import { HttpErrorResponse } from '@angular/common/http';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { ImagemService } from './imagem.service';

describe('ImagemService', () => {
  let service: ImagemService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });

    service = TestBed.inject(ImagemService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('lista imagens com parametros opcionais codificados', () => {
    service.listar('ATENDIMENTO', 8, 'antes do reparo').subscribe();

    const request = httpMock.expectOne('/api/imagens/listar?entityType=ATENDIMENTO&entityId=8&categoria=antes%20do%20reparo');
    expect(request.request.method).toBe('GET');
    expect(request.request.withCredentials).toBeTrue();
    request.flush([]);
  });

  it('lista imagens sem categoria, monta upload e exclui', () => {
    const arquivo = new File(['conteudo'], 'foto.png', { type: 'image/png' });

    service.listar('AVULSO', 2).subscribe();
    let request = httpMock.expectOne('/api/imagens/listar?entityType=AVULSO&entityId=2');
    expect(request.request.method).toBe('GET');
    request.flush([]);

    service.upload({
      entityType: 'AVULSO',
      entityId: 2,
      categoria: 'FINAL',
      arquivo,
      principal: true
    }).subscribe();
    request = httpMock.expectOne('/api/imagens/upload');
    expect(request.request.method).toBe('POST');
    expect(request.request.withCredentials).toBeTrue();
    expect(request.request.body instanceof FormData).toBeTrue();
    expect(request.request.body.get('entityType')).toBe('AVULSO');
    expect(request.request.body.get('entityId')).toBe('2');
    expect(request.request.body.get('categoria')).toBe('FINAL');
    expect(request.request.body.get('arquivo')).toBe(arquivo);
    expect(request.request.body.get('principal')).toBe('true');
    request.flush({ id: 'img-1' });

    service.excluir('img-1').subscribe();
    request = httpMock.expectOne('/api/imagens/img-1');
    expect(request.request.method).toBe('DELETE');
    request.flush(null);

    expect(service.urlConteudo('img-1')).toBe('/api/imagens/img-1/conteudo');
  });

  it('propaga erros da API', () => {
    let capturedError: HttpErrorResponse | undefined;

    service.excluir('img-2').subscribe({
      error: (error) => capturedError = error
    });

    const request = httpMock.expectOne('/api/imagens/img-2');
    request.flush({ message: 'falha' }, { status: 400, statusText: 'Bad Request' });

    expect(capturedError?.status).toBe(400);
  });
});
