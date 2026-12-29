import { Component, input, model } from '@angular/core';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-codigos-produto',
  imports: [FormsModule],
  styles: [`
    :host { display: block; min-width: 0; container-type: inline-size; }
    .form-label { color: var(--fl-link); }
    .editor, .entrada, ul, li { display: flex; align-items: center; gap: .5rem; }
    .editor { align-items: flex-start; }
    .entrada { flex: 0 1 21rem; min-width: 0; }
    input { min-width: 0; }
    ul { flex: 1; flex-wrap: wrap; padding: 0; margin: 0; min-width: 0; list-style: none; }
    li { max-width: 100%; border: 1px solid var(--fl-line); border-radius: 1.5rem;
      padding: .25rem .35rem .25rem .8rem; background: var(--fl-soft); color: var(--fl-ink); }
    li span { overflow-wrap: anywhere; font-variant-numeric: tabular-nums; }
    li button { border: 0; background: transparent; color: var(--fl-remove-icon); font-weight: 700; border-radius: 50%;
      width: 2rem; height: 2rem; flex-shrink: 0; font-size: 1.25rem; }
    li button:hover:enabled { background: var(--fl-line); }
    @container (max-width: 540px) {
      .editor { flex-direction: column; }
      .entrada { width: 100%; flex: auto; }
    }
  `],
  template: `
    <div class="form-label fw-bold">Códigos de barras</div>
    <div class="editor">
      <div class="entrada">
        <input #campo class="form-control" type="text" aria-label="Código de barras"
          autocomplete="off" placeholder="Digite ou leia o código" [disabled]="bloqueado()"
          [(ngModel)]="rascunho" [ngModelOptions]="{standalone:true}" (ngModelChange)="aviso = ''"
          (keydown.enter)="$event.preventDefault(); $event.stopPropagation(); adicionar(); campo.select()"
          (paste)="colar($event)">
        <button class="btn btn-primary" type="button" [disabled]="bloqueado() || !pendente"
          (click)="adicionar(); campo.focus(); campo.select()">Adicionar</button>
      </div>
      <ul aria-label="Códigos adicionados" aria-live="polite">
        @for (codigo of codigos(); track $index) {
          <li><span>{{ codigo }} @if ($first) { <small class="fw-bold">(primário)</small> }</span>
            <button type="button" [disabled]="bloqueado()" [attr.aria-label]="'Remover código ' + codigo"
              (click)="remover($index)">×</button>
          </li>
        }
      </ul>
    </div>
    @if (aviso) { <small role="alert">{{ aviso }}</small> }
  `
})
export class CodigosProdutoComponent {
  readonly codigos = model<string[]>();
  readonly bloqueado = input(false);
  rascunho = '';
  aviso = '';
  get pendente() { return !!this.rascunho.trim(); }

  limpar() {
    this.rascunho = '';
    this.aviso = '';
  }

  adicionar(texto = this.rascunho) {
    if (this.bloqueado()) return;
    const novos = normalizarCodigos(texto.split(/[\r\n]+/));
    if (!novos.length) return;
    if (novos.some(c => c.length > 40)) {
      this.aviso = 'Use até 40 caracteres por código.';
      return;
    }
    const lista = normalizarCodigos(this.codigos());
    const usados = new Set(lista.map(c => c.toUpperCase()));
    this.limpar();
    for (const codigo of novos) {
      const chave = codigo.toUpperCase();
      if (usados.has(chave)) {
        this.aviso = 'Código já adicionado a este produto.';
        continue;
      }
      usados.add(chave);
      lista.push(codigo);
    }
    this.codigos.set(lista);
  }

  colar(evento: ClipboardEvent) {
    const texto = evento.clipboardData?.getData('text') ?? '';
    if (/[\r\n]/.test(texto)) {
      evento.preventDefault();
      this.adicionar(texto);
    }
  }

  remover(indice: number) {
    if (this.bloqueado()) return;
    this.aviso = '';
    this.codigos.update(lista => lista?.filter((_, i) => i !== indice));
  }
}

export function normalizarCodigos(codigos?: string[]) {
  return (codigos ?? []).map(codigo => codigo.trim()).filter(Boolean);
}
