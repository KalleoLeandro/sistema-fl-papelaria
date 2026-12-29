import { Component, computed, input, linkedSignal, model } from '@angular/core';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatInputModule } from '@angular/material/input';

function normalizar(texto: string) {
  return texto.trim().normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
}

@Component({
  selector: 'app-selecao-produto',
  imports: [MatInputModule, MatAutocompleteModule],
  styles: [':host {display:block; min-width:0} mat-form-field {width:100%}'],
  template: `
    <mat-form-field appearance="fill">
      <mat-label>{{ rotulo() }}</mat-label>
      <input #campo matInput [matAutocomplete]="lista" [disabled]="bloqueado()"
        [value]="busca() ?? valor() ?? ''" (input)="digitar(campo)"
        (focus)="campo.select()" (keydown.escape)="busca.set(null)"
        [attr.aria-invalid]="pendente" autocomplete="off">
      <i matSuffix class="fa-solid fa-caret-down me-3" aria-hidden="true" style="pointer-events:none"></i>
      <mat-autocomplete #lista="matAutocomplete" (optionSelected)="selecionar($event.option.value)">
        <mat-option value="">Sem {{ rotulo() === 'Fornecedor principal' ? 'fornecedor' : rotulo().toLowerCase() }}</mat-option>
        @for (nome of filtradas(); track nome) {
          <mat-option [value]="nome">{{ nome }}</mat-option>
        } @empty {
          <mat-option disabled>Nenhuma opção encontrada</mat-option>
        }
      </mat-autocomplete>
    </mat-form-field>
    @if (pendente) {
      <small class="d-block" role="status">Selecione uma opção da lista ou pressione Esc para cancelar.</small>
    }
  `
})
export class SelecaoProdutoComponent {
  readonly rotulo = input.required<string>();
  readonly opcoes = input.required<string[]>();
  readonly bloqueado = input(false);
  readonly valor = model<string | null>();
  readonly busca = linkedSignal<string | null | undefined, string | null>({
    source: this.valor, computation: () => null
  });
  readonly filtradas = computed(() => {
    const termo = normalizar(this.busca() ?? '');
    return this.opcoes().filter(nome => normalizar(nome).includes(termo));
  });
  get pendente() { return this.busca() !== null; }

  digitar(campo: HTMLInputElement) {
    if (campo.value.trim()) {
      this.busca.set(campo.value);
    } else {
      campo.value = '';
      this.selecionar('');
    }
  }

  selecionar(nome: string) {
    if (this.bloqueado() || (nome && !this.opcoes().includes(nome))) return;
    this.valor.set(nome || null);
    this.busca.set(null);
  }
}
