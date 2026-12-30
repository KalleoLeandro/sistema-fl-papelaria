import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '@environments/environment';
import { TextosPdfComponent } from './textos-pdf.component';

describe('Textos padrões de PDF', () => {
  it('carrega os cinco campos e envia alterações e remoções juntas', async () => {
    TestBed.configureTestingModule({
      imports: [TextosPdfComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    const fixture = TestBed.createComponent(TextosPdfComponent);
    const http = TestBed.inject(HttpTestingController);
    const url = environment.apiUrl + '/config/textos-pdf';
    fixture.detectChanges();
    http.expectOne({method: 'GET', url}).flush({EMPRESA_OS: 'Loja', ORDEM_SERVICO: 'OS', GARANTIA_OS: 'Garantia', VENDA: 'Anterior', ORCAMENTO: ''});
    fixture.detectChanges();
    await fixture.whenStable();
    const empresa = fixture.nativeElement.querySelector('#empresa-os');
    expect(empresa.value).toBe('Loja');
    empresa.value = 'Rua Central';
    empresa.dispatchEvent(new Event('input'));
    const campos = fixture.nativeElement.querySelectorAll('textarea:not(#empresa-os)');
    expect(campos.length).toBe(4);
    expect(campos[2].value).toBe('Anterior');
    campos[2].value = '';
    campos[2].dispatchEvent(new Event('input'));
    campos[3].value = 'Condições\nValidade';
    campos[3].dispatchEvent(new Event('input'));
    fixture.nativeElement.querySelector('button').click();
    const req = http.expectOne({method: 'PUT', url});
    expect(req.request.body).toEqual({EMPRESA_OS: 'Rua Central', ORDEM_SERVICO: 'OS', GARANTIA_OS: 'Garantia', VENDA: '', ORCAMENTO: 'Condições\nValidade'});
    req.flush(null);
    http.verify();
  });
});
