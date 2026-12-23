import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { PesquisaCatalogoComponent } from './pesquisa-catalogo.component';

describe('PesquisaCatalogoComponent', () => {
  it('pesquisa o último termo digitado e limpa sem esperar', fakeAsync(() => {
    const fixture = TestBed.createComponent(PesquisaCatalogoComponent);
    const campo = fixture.componentInstance;
    const termos: string[] = [];
    campo.pesquisar.subscribe(termo => termos.push(termo));
    campo.digitar('mo');
    tick(200);
    campo.digitar(' mouse ');
    tick(299);
    expect(termos).toEqual([]);
    tick(1);
    campo.digitar('');
    expect(termos).toEqual(['mouse', '']);
  }));

  it('envia pelo formulário sem repetir a busca pendente', fakeAsync(() => {
    const fixture = TestBed.createComponent(PesquisaCatalogoComponent);
    fixture.componentRef.setInput('alvo', 'produtos');
    fixture.componentRef.setInput('placeholder', 'Nome ou código');
    fixture.detectChanges();
    const pesquisar = jasmine.createSpy('pesquisar');
    fixture.componentInstance.pesquisar.subscribe(pesquisar);
    fixture.componentInstance.digitar('000321');
    fixture.nativeElement.querySelector('form').dispatchEvent(new Event('submit', {cancelable:true}));
    expect(pesquisar).toHaveBeenCalledWith('000321');
    tick(300);
    expect(pesquisar).toHaveBeenCalledTimes(1);
  }));
});
