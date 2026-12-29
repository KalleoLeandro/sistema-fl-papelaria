import { CodigoInternoPipe } from '@utils/codigo';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../shared/ordenacao-tabela';
import { CommonModule, CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { Router } from '@angular/router';
import { Produto } from '@models/produto';
import { ProdutoService } from '@services/produto.service';
import { ToastService } from '@services/toast.service';

@Component({
  selector: 'app-produtos-em-falta',
  imports: [CodigoInternoPipe, CabecalhoOrdenavelComponent, CommonModule, CurrencyPipe, MatButtonModule],
  templateUrl: './em-falta.component.html',
  styleUrl: './em-falta.component.css'
})
export class EmFaltaComponent implements OnInit {
  readonly ordenacaoTabela1 = new OrdenacaoTabela();

  ordenarTabela1(itens: ReturnType<typeof this.produtos>) {
    return this.ordenacaoTabela1.ordenar(itens, {
      deficit: item => item.estoque_minimo - item.estoque_atual,
    });
  }


  private readonly router = inject(Router);
  private readonly produtoService = inject(ProdutoService);
  private readonly toastService = inject(ToastService);

  public readonly produtos = signal<Produto[]>([]);

  public ngOnInit(): void {
    this.carregar();
  }

  public carregar(): void {
    this.produtoService.listarEmFalta().subscribe({
      next: (response) => this.produtos.set(response || []),
      error: () => this.toastService.error('Nao foi possivel carregar os produtos em falta.')
    });
  }

  public voltarParaDashboard(): void {
    this.router.navigate(['/dashboard']);
  }

  public editar(codigo: string): void {
    this.router.navigate(['/produtos/codigo', codigo]);
  }

  public get totalProdutos(): number {
    return this.produtos().length;
  }
}
