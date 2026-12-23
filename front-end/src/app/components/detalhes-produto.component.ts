import { Component, inject, input, model } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { toSignal } from '@angular/core/rxjs-interop';
import { catchError, of } from 'rxjs';
import { ProdutoService } from '@services/produto.service';
import { DetalhesProduto, descricaoProduto } from '@models/detalhes-produto';

@Component({
  selector: 'app-detalhes-produto',
  imports: [FormsModule, MatFormFieldModule, MatInputModule],
  styles: [`
    :host { display: grid; grid-column: 1/-1; grid-template-columns: repeat(auto-fit, minmax(min(100%, 210px), 1fr)); gap: 1rem; }
    mat-form-field { min-width: 0; }
    .descricao { grid-column: 1/-1; white-space: pre-line; overflow-wrap: anywhere; color: var(--fl-ink);
      background: var(--fl-soft); padding: 1rem; border-radius: var(--fl-radius); }
    .descricao strong { display: block; font-size: .8rem; color: var(--fl-link); margin-bottom: .4rem; }
  `],
  template: `
    <mat-form-field appearance="fill">
      <mat-label>Categoria</mat-label>
      <input matInput list="categorias-produto" maxlength="100" placeholder="Selecione ou digite"
        [disabled]="bloqueado()" [ngModel]="dados()?.categoria" (ngModelChange)="alterar('categoria', $event)">
      <datalist id="categorias-produto">
        @for (nome of categorias(); track nome) { <option [value]="nome"></option> }
      </datalist>
    </mat-form-field>
    <mat-form-field appearance="fill">
      <mat-label>Marca</mat-label>
      <input matInput maxlength="100" [disabled]="bloqueado()" [ngModel]="dados()?.marca" (ngModelChange)="alterar('marca', $event)">
    </mat-form-field>
    <mat-form-field appearance="fill">
      <mat-label>Fornecedor principal</mat-label>
      <input matInput maxlength="200" [disabled]="bloqueado()" [ngModel]="dados()?.fornecedorPrincipal ?? fornecedor()"
        (ngModelChange)="alterar('fornecedorPrincipal', $event)" [placeholder]="fornecedor()">
    </mat-form-field>
    <mat-form-field appearance="fill">
      <mat-label>Código de referência</mat-label>
      <input matInput maxlength="60" [disabled]="bloqueado()" [ngModel]="dados()?.codigoRef" (ngModelChange)="alterar('codigoRef', $event)">
    </mat-form-field>
    <mat-form-field appearance="fill">
      <mat-label>CEST</mat-label>
      <input matInput inputmode="numeric" maxlength="7" pattern="[0-9]{6,7}" [disabled]="bloqueado()"
        [ngModel]="dados()?.cest" (ngModelChange)="alterar('cest', $event)">
    </mat-form-field>
    <mat-form-field appearance="fill">
      <mat-label>Observações</mat-label>
      <textarea matInput rows="2" maxlength="2000" [disabled]="bloqueado()" [ngModel]="complemento()"
        (ngModelChange)="complemento.set($event)"></textarea>
    </mat-form-field>
    <div class="descricao"><strong>Descrição automática</strong>{{ descricaoProduto(dados(), complemento(), fornecedor()) || 'Preencha os campos acima para gerar a descrição.' }}</div>
  `
})
export class DetalhesProdutoComponent {
  readonly dados = model<DetalhesProduto>();
  readonly complemento = model<string>();
  readonly fornecedor = input('');
  readonly bloqueado = input(false);
  readonly descricaoProduto = descricaoProduto;
  readonly categorias = toSignal(inject(ProdutoService).categorias().pipe(catchError(() => of([]))), { initialValue: [] });

  alterar(campo: keyof DetalhesProduto, valor: string) {
    this.dados.update(atual => ({ ...atual, [campo]: valor }));
  }
}
