import { Component, inject, Input, output, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { CategoriaFinanceira, FinanceiroService } from '@services/financeiro.service';
import { getHttpErrorMessage } from '@utils/http-error.util';

@Component({
  selector: 'app-categoria-financeira',
  imports: [FormsModule, MatButtonModule, MatInputModule, MatSelectModule],
  styles: [`
    :host { display:block; min-width:0; grid-column:1/-1 }
    .linha {display:flex; flex-wrap:wrap; align-items:center; gap:.6rem}
    mat-form-field {flex:1 1 200px; min-width:0}
    p {color:var(--fl-muted)}
  `],
  template: `
    <div class="linha">
      <mat-form-field appearance="fill">
        <mat-label>{{ compra ? 'Categoria da conta a pagar' : 'Categoria' }}</mat-label>
        <mat-select required [value]="valor" (selectionChange)="valorChange.emit($event.value)"
          [disabled]="bloqueado || aberto">
          @for (cat of opcoes; track cat.codigo) {
            <mat-option [value]="cat.codigo">{{cat.nome}}</mat-option>
          }
        </mat-select>
      </mat-form-field>
      @if (!aberto) {
        <button mat-stroked-button type="button" [disabled]="bloqueado || !opcoes.length"
          (click)="abrir()">Nova categoria</button>
      }
    </div>
    @if (aberto) {
      <p>{{ compra ? 'A nova categoria pertence ao grupo Compra de estoque.' : 'O grupo define como a categoria aparece nos relatórios.' }}</p>
      <div class="linha">
        <mat-form-field>
          <mat-label>Nome da categoria</mat-label>
          <input matInput [(ngModel)]="nome" [ngModelOptions]="{standalone:true}" maxlength="100"
            [disabled]="salvando" (keydown.enter)="$event.preventDefault(); salvar()">
        </mat-form-field>
        @if (!compra) {
          <mat-form-field>
            <mat-label>Grupo padrão</mat-label>
            <mat-select [value]="grupo" (selectionChange)="grupo=$event.value" [disabled]="salvando">
              @for (cat of opcoes; track cat.codigo) {
                @if (!cat.grupo) { <mat-option [value]="cat.codigo">{{cat.nome}}</mat-option> }
              }
            </mat-select>
          </mat-form-field>
        }
        <button mat-flat-button type="button" [disabled]="!nome.trim() || !grupo || salvando || bloqueado"
          (click)="salvar()">Adicionar categoria</button>
        <button mat-button type="button" [disabled]="salvando" (click)="aberto=false; erro=''">Cancelar</button>
      </div>
    }
    @if (erro) { <div role="alert" class="alert alert-danger">{{erro}}</div> }
  `
})
export class CategoriaFinanceiraComponent implements OnInit {
  private readonly financeiro = inject(FinanceiroService);
  @Input({required:true}) tipo!: 'PAGAR'|'RECEBER';
  @Input() compra = false;
  @Input() bloqueado = false;
  @Input() valor?: string|null;
  @Input() opcoes: CategoriaFinanceira[] = [];
  readonly valorChange = output<string>();
  readonly criada = output<CategoriaFinanceira>();
  aberto = false;
  salvando = false;
  nome = '';
  grupo = '';
  erro = '';

  ngOnInit() {
    if (!this.compra) return;
    this.opcoes = [{codigo:'COMPRA_ESTOQUE',nome:'Compra de estoque'}];
    this.financeiro.categorias().subscribe({
      next: lista => this.opcoes = lista['PAGAR'].filter(c => (c.grupo || c.codigo) === 'COMPRA_ESTOQUE'),
      error: () => this.erro = 'Não foi possível carregar as categorias personalizadas.'
    });
  }

  abrir() {
    this.nome = this.erro = '';
    const atual = this.opcoes.find(c => c.codigo === this.valor);
    this.grupo = this.compra ? 'COMPRA_ESTOQUE' : atual?.grupo || atual?.codigo || '';
    this.aberto = true;
  }

  salvar() {
    if (this.salvando || this.bloqueado || !this.nome.trim() || !this.grupo) return;
    this.salvando = true;
    this.financeiro.criarCategoria(this.tipo,this.nome.trim(),this.grupo).subscribe({
      next: cat => {
        this.salvando = this.aberto = false;
        this.erro = '';
        if (this.compra) this.opcoes = [...this.opcoes,cat];
        this.criada.emit(cat);
        this.valorChange.emit(cat.codigo);
      },
      error: e => {
        this.salvando = false;
        this.erro = getHttpErrorMessage(e,'Não foi possível criar a categoria.');
      }
    });
  }
}
