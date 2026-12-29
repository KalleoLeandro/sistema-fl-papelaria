import { TestBed } from '@angular/core/testing';
import { CodigosProdutoComponent } from './codigos-produto.component';

describe('Códigos de barras adicionais', () => {
  it('adiciona pelo leitor e pelo botão e remove apenas o código escolhido', async () => {
    const fixture = TestBed.createComponent(CodigosProdutoComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('input');
    const digitar = (valor: string) => {
      input.value = valor;
      input.dispatchEvent(new Event('input'));
      fixture.detectChanges();
    };
    digitar('00123');
    input.dispatchEvent(new KeyboardEvent('keydown', {key: 'Enter'}));
    digitar('ABC');
    fixture.nativeElement.querySelector('.entrada button').click();
    fixture.detectChanges();
    expect(fixture.componentInstance.codigos()).toEqual(['00123', 'ABC']);
    expect(fixture.nativeElement.querySelectorAll('li small').length).toBe(1);
    expect(fixture.nativeElement.querySelector('li').textContent).toContain('00123 (primário)');
    expect(getComputedStyle(fixture.nativeElement.querySelector('li button')).color).toBe('rgb(204, 23, 23)');
    fixture.nativeElement.querySelector('li button').click();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('li').textContent).toContain('ABC (primário)');
    expect(fixture.componentInstance.codigos()).toEqual(['ABC']);
  });

  it('mantém os códigos antigos, descarta repetições e respeita o bloqueio', () => {
    const fixture = TestBed.createComponent(CodigosProdutoComponent);
    const editor = fixture.componentInstance;
    fixture.componentRef.setInput('codigos', ['001']);
    editor.adicionar('001\r\n002\n 002 ');
    expect(editor.codigos()).toEqual(['001', '002']);
    expect(editor.aviso).toContain('já adicionado');
    editor.adicionar('1'.repeat(41));
    expect(editor.aviso).toContain('40');
    fixture.componentRef.setInput('bloqueado', true);
    editor.remover(0);
    editor.adicionar('003');
    expect(editor.codigos()).toEqual(['001', '002']);
  });
});
