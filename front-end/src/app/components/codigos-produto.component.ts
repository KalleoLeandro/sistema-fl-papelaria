import { Component, input, model } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

@Component({
  selector: 'app-codigos-produto',
  imports: [FormsModule, MatFormFieldModule, MatInputModule],
  styles: [':host, mat-form-field { display:block; width:100% }'],
  template: `
    <mat-form-field appearance="fill">
      <mat-label>Códigos de barras adicionais</mat-label>
      <textarea matInput rows="2" placeholder="Um código por linha" [disabled]="bloqueado()"
        [ngModel]="texto()" (ngModelChange)="alterar($event)"
        [ngModelOptions]="{standalone:true}"></textarea>
    </mat-form-field>
    <small>Um código por linha. Se um código também pertencer a outro produto, escolha o cadastro ao registrar a entrada.</small>
  `
})
export class CodigosProdutoComponent {
  readonly codigos = model<string[]>();
  readonly bloqueado = input(false);
  texto() { return this.codigos()?.join('\n') ?? ''; }
  alterar(texto: string) { this.codigos.set(texto.split('\n')); }
}

export function normalizarCodigos(codigos?: string[]) {
  return (codigos ?? []).map(codigo => codigo.trim()).filter(Boolean);
}
