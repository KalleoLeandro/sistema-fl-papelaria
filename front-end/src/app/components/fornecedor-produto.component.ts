import { Component, computed, inject, input, model, OnInit, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { Fornecedor } from '@models/fornecedor';
import { ProdutoService } from '@services/produto.service';
import { CadastrarFornecedorComponent } from '../pages/fornecedores/cadastrar/cadastrar-fornecedor.component';

/** Seleção do fornecedor principal, com cadastro em janela para preservar o formulário aberto. */
@Component({
  selector: 'app-fornecedor-produto',
  imports: [MatButtonModule, MatFormFieldModule, MatSelectModule],
  styles: [`
    :host { display: flex; flex-wrap: wrap; align-items: center; gap: .6rem; min-width: 0; }
    mat-form-field { flex: 1 1 180px; min-width: 0; }
    .alert { flex: 1 1 100%; }
  `],
  template: `
    <mat-form-field appearance="fill">
      <mat-label>Fornecedor principal</mat-label>
      <mat-select [value]="valor() || null" (selectionChange)="valor.set($event.value)" [disabled]="bloqueado()">
        <mat-option [value]="null">Sem fornecedor</mat-option>
        @for (nome of opcoes(); track nome) { <mat-option [value]="nome">{{ nome }}</mat-option> }
      </mat-select>
    </mat-form-field>
    <button mat-stroked-button type="button" [disabled]="bloqueado()" (click)="cadastrar()">Novo fornecedor</button>
    @if (erro()) { <div role="alert" class="alert alert-danger">Não foi possível carregar os fornecedores.</div> }
  `
})
export class FornecedorProdutoComponent implements OnInit {
  private readonly produtos = inject(ProdutoService);
  private readonly dialog = inject(MatDialog);
  readonly valor = model<string | null>();
  readonly bloqueado = input(false);
  readonly erro = signal(false);
  private readonly lista = signal<string[]>([]);
  // Mantém visível o nome já gravado no produto, mesmo que a lista não o contenha.
  readonly opcoes = computed(() => {
    const atual = this.valor();
    return [...new Set(atual ? [...this.lista(), atual] : this.lista())]
      .sort((a, b) => a.localeCompare(b, 'pt-BR'));
  });

  ngOnInit() {
    this.produtos.opcoes('fornecedores').subscribe({
      next: nomes => this.lista.update(atuais => [...nomes, ...atuais]),
      error: () => this.erro.set(true)
    });
  }

  cadastrar() {
    this.dialog.open<CadastrarFornecedorComponent, void, Fornecedor>(CadastrarFornecedorComponent, {
      width: '960px', maxWidth: '96vw', maxHeight: 'calc(100vh - 160px)', disableClose: true, ariaLabel: 'Cadastrar fornecedor'
    }).afterClosed().subscribe(fornecedor => {
      if (!fornecedor) return;
      // O banco grava os nomes de fornecedor em maiúsculas.
      const nome = (fornecedor.nome_fantasia?.trim() || fornecedor.razao_social.trim()).toUpperCase();
      this.lista.update(nomes => [...nomes, nome]);
      this.valor.set(nome);
    });
  }
}
