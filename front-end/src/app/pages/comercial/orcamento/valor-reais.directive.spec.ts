import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ValorReaisDirective } from './valor-reais.directive';

@Component({
  standalone: true,
  imports: [ValorReaisDirective],
  template: '<input [(valorReais)]="valor">'
})
class CampoTeste {
  valor = 85;
}

describe('Valor em reais no fechamento', () => {
  it('aceita reais inteiros, vírgula inicial e centavos e formata ao sair', () => {
    const fixture = TestBed.createComponent(CampoTeste);
    fixture.detectChanges();
    const campo: HTMLInputElement = fixture.nativeElement.querySelector('input');
    spyOn(campo, 'select');
    campo.dispatchEvent(new FocusEvent('focus'));
    const digitar = (valor: string) => {
      campo.value = valor;
      campo.dispatchEvent(new Event('input'));
      fixture.detectChanges();
    };
    digitar('25');
    expect(fixture.componentInstance.valor).toBe(25);
    digitar(',5');
    expect(campo.value).toBe('0,5');
    expect(fixture.componentInstance.valor).toBe(0.5);
    digitar('0,05');
    expect(fixture.componentInstance.valor).toBe(0.05);
    campo.dispatchEvent(new FocusEvent('blur'));
    expect(campo.value).toContain('0,05');
  });
});
