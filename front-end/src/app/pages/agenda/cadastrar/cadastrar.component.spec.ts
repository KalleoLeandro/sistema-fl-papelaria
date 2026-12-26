import { TestBed } from '@angular/core/testing';
import { MAT_FORM_FIELD_DEFAULT_OPTIONS } from '@angular/material/form-field';
import { provideRouter } from '@angular/router';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { of } from 'rxjs';
import { AgendamentoService } from '@services/agendamento.service';
import { CadastrarComponent } from './cadastrar.component';

describe('Campos da agenda', () => {
  it('mantém os rótulos acima dos campos nos dois temas', async () => {
    TestBed.configureTestingModule({
      imports: [CadastrarComponent],
      providers: [provideRouter([]), provideNoopAnimations(),
        { provide: MAT_FORM_FIELD_DEFAULT_OPTIONS, useValue: { floatLabel: 'always', subscriptSizing: 'dynamic' } },
        { provide: AgendamentoService, useValue: { listarTipos: () => of(['Entrega']) } }]
    });
    const fixture = TestBed.createComponent(CadastrarComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.componentInstance.cadastroForm.controls.titulo.setValue('Reunião');
    fixture.detectChanges();
    const raiz = document.documentElement;
    const original = raiz.getAttribute('data-tema');
    try {
      for (const tema of ['claro','escuro']) {
        raiz.setAttribute('data-tema',tema);
        const campos = (fixture.nativeElement as HTMLElement).querySelectorAll<HTMLElement>('.agenda-form .mat-mdc-text-field-wrapper');
        expect(campos.length).toBeGreaterThan(5);
        campos.forEach(campo => {
          const rotulo = campo.querySelector('label')!;
          expect(rotulo.getBoundingClientRect().bottom).withContext(rotulo.innerText)
            .toBeLessThan(campo.getBoundingClientRect().top);
          expect(getComputedStyle(campo).borderTopStyle).toBe('solid');
          expect(getComputedStyle(rotulo).fontWeight).toBe('700');
        });
      }
    } finally {
      if (original === null) raiz.removeAttribute('data-tema');
      else raiz.setAttribute('data-tema',original);
    }
  });
});
