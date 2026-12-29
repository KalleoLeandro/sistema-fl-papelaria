import { Component, computed, inject, input, model, OnInit, signal, viewChild } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { SelecaoProdutoComponent } from './selecao-produto.component';
import { Fornecedor } from '@models/fornecedor';
import { ProdutoService } from '@services/produto.service';
import { CadastrarFornecedorComponent } from '../pages/fornecedores/cadastrar/cadastrar-fornecedor.component';

/** Seleção do fornecedor principal, com cadastro em janela para preservar o formulário aberto. */
@Component({
  selector: 'app-fornecedor-produto',
  imports: [MatButtonModule, SelecaoProdutoComponent],
  styles: [`
    :host { display: flex; flex-wrap: wrap; align-items: center; gap: .6rem; min-width: 0; }
    app-selecao-produto { flex: 1 1 180px; min-width: 0; }
    .alert { flex: 1 1 100%; }
  `],
  template: `
    <app-selecao-produto rotulo="Fornecedor principal" [opcoes]="opcoes()" [bloqueado]="bloqueado()" [(valor)]="valor" />
    <button mat-stroked-button type="button" [disabled]="bloqueado()" (click)="cadastrar()">Novo fornecedor</button>
    @if (erro()) { <div role="alert" class="alert alert-danger">Não foi possível carregar os fornecedores.</div> }
  `
})
export class FornecedorProdutoComponent implements OnInit {
  private readonly produtos = inject(ProdutoService);
  private readonly dialog = inject(MatDialog);
  readonly selecao = viewChild(SelecaoProdutoComponent);
  readonly valor = model<string | null>();
  readonly bloqueado = input(false);
  readonly erro = signal(false);
  private readonly lista = signal<string[]>([]);
  readonly opcoes = computed(() => [...new Set(this.lista())].sort((a, b) => a.localeCompare(b, 'pt-BR')));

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
      this.selecao()?.busca.set(null);
      this.valor.set(nome);
    });
  }
}
