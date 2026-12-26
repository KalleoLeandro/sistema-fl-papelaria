import { Component, input, model, viewChildren } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { FornecedorProdutoComponent } from './fornecedor-produto.component';
import { OpcaoProdutoComponent } from './opcao-produto.component';
import { DetalhesProduto, descricaoProduto } from '@models/detalhes-produto';

@Component({
  selector: 'app-detalhes-produto',
  imports: [FornecedorProdutoComponent, OpcaoProdutoComponent, FormsModule, MatFormFieldModule, MatInputModule],
  styles: [`
    :host { display: grid; grid-column: 1/-1; grid-template-columns: repeat(auto-fit, minmax(min(100%, 220px), 1fr)); align-items: start; gap: 1rem; }
    mat-form-field { min-width: 0; }
    .fornecedor { grid-column: 1/-2; }
    .observacoes { grid-column: -2/-1; }
    /* Com cinco ou mais colunas, as observações completam a linha da categoria. */
    @container (min-width: 1164px) {
      .observacoes { grid-column: 5/-1; }
      .fornecedor { grid-column: 1/-1; order: 1; }
      .descricao { order: 2; }
    }
    .descricao { grid-column: 1/-1; white-space: pre-line; overflow-wrap: anywhere; color: var(--fl-ink);
      background: var(--fl-soft); padding: 1rem; border-radius: var(--fl-radius); }
    .descricao strong { display: block; font-size: .8rem; color: var(--fl-link); margin-bottom: .4rem; }
  `],
  template: `
    <app-opcao-produto tipo="categorias" rotulo="Categoria" [bloqueado]="bloqueado()"
      [valor]="dados()?.categoria" (valorChange)="alterar('categoria', $event)" />
    <app-opcao-produto tipo="marcas" rotulo="Marca" [bloqueado]="bloqueado()"
      [valor]="dados()?.marca" (valorChange)="alterar('marca', $event)" />
    <mat-form-field appearance="fill">
      <mat-label>Código de referência</mat-label>
      <input matInput maxlength="60" [disabled]="bloqueado()" [ngModel]="dados()?.codigoRef" (ngModelChange)="alterar('codigoRef', $event)">
    </mat-form-field>
    <mat-form-field appearance="fill">
      <mat-label>CEST</mat-label>
      <input matInput inputmode="numeric" maxlength="7" pattern="[0-9]{6,7}" [disabled]="bloqueado()"
        [ngModel]="dados()?.cest" (ngModelChange)="alterar('cest', $event)">
    </mat-form-field>
    <app-fornecedor-produto class="fornecedor" [bloqueado]="bloqueado()"
      [valor]="dados()?.fornecedorPrincipal || fornecedor()" (valorChange)="alterar('fornecedorPrincipal', $event)" />
    <mat-form-field appearance="fill" class="observacoes">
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
  private readonly opcoes = viewChildren(OpcaoProdutoComponent);

  /** Há uma categoria ou marca digitada que ainda não foi adicionada. */
  get pendente() {
    return this.opcoes().some(opcao => opcao.aberto());
  }

  alterar(campo: keyof DetalhesProduto, valor: string | null | undefined) {
    this.dados.update(atual => ({ ...atual, [campo]: valor }));
  }
}
