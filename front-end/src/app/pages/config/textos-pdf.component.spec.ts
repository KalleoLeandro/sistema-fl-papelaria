import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '@environments/environment';
import { TextosPdfComponent } from './textos-pdf.component';

describe('Textos padrões de PDF', () => {
  it('carrega os três campos e envia alterações e remoções juntas', async () => {
    TestBed.configureTestingModule({
      imports: [TextosPdfComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    const fixture = TestBed.createComponent(TextosPdfComponent);
    const http = TestBed.inject(HttpTestingController);
    const url = environment.apiUrl + '/config/textos-pdf';
    fixture.detectChanges();
    http.expectOne({method: 'GET', url}).flush({ORDEM_SERVICO: 'OS', VENDA: 'Anterior', ORCAMENTO: ''});
    fixture.detectChanges();
    await fixture.whenStable();
    const campos = fixture.nativeElement.querySelectorAll('textarea');
    expect(campos.length).toBe(3);
    expect(campos[1].value).toBe('Anterior');
    campos[1].value = '';
    campos[1].dispatchEvent(new Event('input'));
    campos[2].value = 'Condições\nValidade';
    campos[2].dispatchEvent(new Event('input'));
    fixture.nativeElement.querySelector('button').click();
    const req = http.expectOne({method: 'PUT', url});
    expect(req.request.body).toEqual({ORDEM_SERVICO: 'OS', VENDA: '', ORCAMENTO: 'Condições\nValidade'});
    req.flush(null);
    http.verify();
  });
});
