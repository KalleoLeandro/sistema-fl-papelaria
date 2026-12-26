import { Component, computed, inject, input, model, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ProdutoService, TipoOpcaoProduto } from '@services/produto.service';
import { getHttpErrorMessage } from '@utils/http-error.util';

/** Seleção de categoria ou marca do produto, com inclusão na própria tela. */
@Component({
  selector: 'app-opcao-produto',
  imports: [FormsModule, MatButtonModule, MatInputModule, MatSelectModule],
  styles: [`
    :host { display: block; min-width: 0; }
    .linha { display: flex; align-items: center; gap: .35rem; }
    mat-form-field { flex: 1 1 0; min-width: 0; }
    .linha button { flex: 0 0 2.5rem; min-width: 0; padding: 0; }
  `],
  template: `
    <div class="linha">
      @if (!aberto()) {
        <mat-form-field appearance="fill">
          <mat-label>{{ rotulo() }}</mat-label>
          <mat-select [value]="valor() || null" (selectionChange)="valor.set($event.value)" [disabled]="bloqueado()">
            <mat-option [value]="null">Sem {{ rotulo().toLowerCase() }}</mat-option>
            @for (nome of opcoes(); track nome) { <mat-option [value]="nome">{{ nome }}</mat-option> }
          </mat-select>
        </mat-form-field>
        <button mat-stroked-button type="button" [disabled]="bloqueado()" (click)="abrir()"
          [attr.aria-label]="'Nova ' + rotulo().toLowerCase()" [title]="'Nova ' + rotulo().toLowerCase()">
          <i class="fa-solid fa-plus m-0" aria-hidden="true"></i>
        </button>
      } @else {
        <mat-form-field appearance="fill">
          <mat-label>Nova {{ rotulo().toLowerCase() }}</mat-label>
          <input matInput maxlength="100" [(ngModel)]="nome" [ngModelOptions]="{standalone:true}"
            [disabled]="salvando()" (keydown.enter)="$event.preventDefault(); salvar()"
            (keydown.escape)="$event.stopPropagation(); cancelar()">
        </mat-form-field>
        <button mat-flat-button type="button" [disabled]="!nome.trim() || salvando() || bloqueado()" (click)="salvar()"
          [attr.aria-label]="'Adicionar ' + rotulo().toLowerCase()" [title]="'Adicionar ' + rotulo().toLowerCase()">
          <i class="fa-solid fa-check m-0" aria-hidden="true"></i>
        </button>
        <button mat-stroked-button type="button" [disabled]="salvando()" (click)="cancelar()" aria-label="Cancelar" title="Cancelar">
          <i class="fa-solid fa-xmark m-0" aria-hidden="true"></i>
        </button>
      }
    </div>
    @if (erro()) { <div role="alert" class="alert alert-danger">{{ erro() }}</div> }
  `
})
export class OpcaoProdutoComponent implements OnInit {
  private readonly produtos = inject(ProdutoService);
  readonly tipo = input.required<TipoOpcaoProduto>();
  readonly rotulo = input.required<string>();
  readonly valor = model<string | null>();
  readonly bloqueado = input(false);
  readonly aberto = signal(false);
  readonly salvando = signal(false);
  readonly erro = signal('');
  private readonly lista = signal<string[]>([]);
  // Mantém visível o valor já gravado no produto, mesmo que a lista não o contenha.
  readonly opcoes = computed(() => {
    const atual = this.valor();
    return [...new Set(atual ? [...this.lista(), atual] : this.lista())]
      .sort((a, b) => a.localeCompare(b, 'pt-BR'));
  });
  nome = '';

  ngOnInit() {
    this.produtos.opcoes(this.tipo()).subscribe({
      next: nomes => this.lista.update(atuais => [...nomes, ...atuais]),
      error: () => this.erro.set('Não foi possível carregar as opções de ' + this.rotulo().toLowerCase() + '.')
    });
  }

  abrir() {
    this.nome = '';
    this.erro.set('');
    this.aberto.set(true);
  }

  cancelar() {
    if (this.salvando()) return;
    this.aberto.set(false);
    this.erro.set('');
  }

  salvar() {
    const nome = this.nome.trim();
    if (!nome || this.salvando() || this.bloqueado()) return;
    this.salvando.set(true);
    this.produtos.criarOpcao(this.tipo(), nome).subscribe({
      next: opcao => {
        this.lista.update(nomes => [...nomes, opcao.nome]);
        this.valor.set(opcao.nome);
        this.salvando.set(false);
        this.cancelar();
      },
      error: erro => {
        this.salvando.set(false);
        this.erro.set(getHttpErrorMessage(erro, 'Não foi possível incluir a ' + this.rotulo().toLowerCase() + '.'));
      }
    });
  }
}
