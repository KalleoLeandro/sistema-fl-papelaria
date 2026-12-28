import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { ComercialService, ContagemDinheiro } from '@services/comercial.service';
import { ContadorComponent } from './contador.component';

it('grava ao fechar, recupera ao abrir e zera sem excluir denominações', () => {
  let salvo: ContagemDinheiro[] = [
    { tipo: 'MOEDA', centavos: 1, quantidade: 0 },
    { tipo: 'MOEDA', centavos: 100, quantidade: 0 },
    { tipo: 'CEDULA', centavos: 100, quantidade: 0 },
    { tipo: 'CEDULA', centavos: 20000, quantidade: 0 }
  ];
  let falhar = false;
  const service = {
    contagem: () => of(structuredClone(salvo)),
    salvarContagem: (valores: ContagemDinheiro[]) => {
      if (falhar) return throwError(() => new Error());
      salvo = structuredClone(valores);
      return of(undefined);
    }
  };
  TestBed.configureTestingModule({ providers: [{provide: ComercialService, useValue: service}] });
  const fixture = TestBed.createComponent(ContadorComponent);
  fixture.detectChanges();
  const el: HTMLElement = fixture.nativeElement;
  const janela = el.querySelector('dialog')!;
  function abrir() {
    el.querySelector('button')!.click();
    fixture.detectChanges();
  }
  abrir();
  const campos = el.querySelectorAll('input');
  ['3','2','1','2'].forEach((valor, i) => {
    campos[i].value = valor;
    campos[i].dispatchEvent(new Event('input'));
  });
  expect(fixture.componentInstance.totalCentavos).toBe(40303);
  expect(salvo[0].quantidade).toBe(0);
  const fechar = el.querySelector<HTMLButtonElement>('button[type=submit]')!;
  falhar = true;
  fechar.click();
  expect(janela.open).toBeTrue();
  falhar = false;
  fechar.click();
  expect(janela.open).toBeFalse();
  expect(salvo.map(i => i.quantidade)).toEqual([3,2,1,2]);
  abrir();
  expect(fixture.componentInstance.totalCentavos).toBe(40303);
  el.querySelector<HTMLButtonElement>('footer button[type=button]')!.click();
  expect(salvo.map(i => i.quantidade)).toEqual([0,0,0,0]);
  expect(fixture.componentInstance.totalCentavos).toBe(0);
  janela.dispatchEvent(new Event('cancel', {cancelable: true}));
  expect(janela.open).toBeFalse();
});
