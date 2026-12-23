import { Component, booleanAttribute, inject, input } from '@angular/core';
import { DOCUMENT } from '@angular/common';

@Component({
  selector: 'app-tema',
  styles: [`
    :host { display: inline-flex; flex: none; }
    button {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      gap: .5rem;
      min-height: 40px;
      min-width: 40px;
      color: var(--fl-link);
      cursor: pointer;
      border-radius: 999px;
    }
    button.com-rotulo {
      padding: 0 .85rem;
      border: 1px solid var(--fl-line);
      background: var(--fl-panel);
      font: 600 .8125rem/1.2 var(--font-sans);
    }
    button:hover { background: rgba(var(--fl-blue-rgb), .12); }
    @media (max-width: 360px) {
      button.com-rotulo { padding: 0 .5rem; gap: .25rem; font-size: .75rem; }
    }
  `],
  template: `
    <button type="button" (click)="alternar()" [class.com-rotulo]="comRotulo()"
      [attr.aria-label]="comRotulo() ? null : 'Modo escuro'"
      [attr.aria-pressed]="comRotulo() ? null : escuro" [title]="escuro ? 'Usar modo claro' : 'Usar modo escuro'">
      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
           stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        @if (escuro) {
          <circle cx="12" cy="12" r="4" />
          <path d="M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5m11 11L19 19M5 19l1.5-1.5m11-11L19 5" />
        } @else {
          <path d="M21 13A9 9 0 0 1 11 3a9 9 0 1 0 10 10Z" />
        }
      </svg>
      @if (comRotulo()) { {{ escuro ? 'Modo claro' : 'Modo escuro' }} }
    </button>
  `
})
export class TemaComponent {
  readonly comRotulo = input(false, { transform: booleanAttribute });
  private readonly raiz = inject(DOCUMENT).documentElement;
  get escuro() { return this.raiz.dataset['tema'] === 'escuro'; }

  alternar() {
    const tema = this.escuro ? 'claro' : 'escuro';
    this.raiz.dataset['tema'] = tema;
    localStorage.setItem('fl.tema', tema);
  }
}
