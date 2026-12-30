import { PreferenciaPaginacao } from '../../../../shared/preferencia-paginacao';
import { CodigoInternoPipe } from '@utils/codigo';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../../shared/ordenacao-tabela';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { CommonModule, CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ListaPaginada } from '@models/lista-paginada';
import { Orcamento } from '@models/orcamento';
import { ComercialService } from '@services/comercial.service';
import { ToastService } from '@services/toast.service';

@Component({
  selector: 'app-comercial-orcamentos-listar',
  imports: [CodigoInternoPipe, CabecalhoOrdenavelComponent, CommonModule, FormsModule, CurrencyPipe, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule, RouterLink],
  templateUrl: './listar.component.html',
  styleUrl: './listar.component.css'
})
export class ListarComponent implements OnInit {
  readonly ordenacaoTabela1 = new OrdenacaoTabela(() => { this.page = 1; this.atualizarQueryParams(); this.carregar(); });

  private readonly acompanhar = atualizacaoDaTela();
  private readonly router = inject(Router);
  private readonly activatedRoute = inject(ActivatedRoute);
  private readonly comercialService = inject(ComercialService);
  private readonly toastService = inject(ToastService);

  public readonly orcamentos = signal<ListaPaginada<Orcamento>>({ lista: [], total: 0 });
  public paginacao = [
    { numero: 10, descricao: '10 por pagina' },
    { numero: 25, descricao: '25 por pagina' },
    { numero: 50, descricao: '50 por pagina' }
  ];
  public pesquisa = '';
  public inicio = '';
  public fim = '';
  public origemTipo = '';
  private readonly preferencia = new PreferenciaPaginacao('comercial/orcamentos');
  public limit = 10;
  public page = 1;
  public totalPages = 0;
  public readonly origens = [
    { valor: '', descricao: 'Todas as origens' },
    { valor: 'ATENDIMENTO', descricao: 'Atendimento' },
    { valor: 'MANUTENCAO', descricao: 'Manutenção' },
    { valor: 'AVULSO', descricao: 'Avulso' },
    { valor: 'LIVRE', descricao: 'Sem OS' },
    { valor: 'PDV', descricao: 'PDV' }
  ];

  ngOnInit(): void {
    this.acompanhar(['orcamentos', 'portal'], () => this.carregar());

    const pageParam = Number(this.activatedRoute.snapshot.queryParamMap.get('page'));
    this.limit = this.preferencia.ler(this.activatedRoute.snapshot.queryParamMap.get('limit'));
    this.pesquisa = this.activatedRoute.snapshot.queryParamMap.get('pesquisa') || '';
    this.inicio = this.activatedRoute.snapshot.queryParamMap.get('inicio') || '';
    this.fim = this.activatedRoute.snapshot.queryParamMap.get('fim') || '';
    this.origemTipo = (this.activatedRoute.snapshot.queryParamMap.get('origemTipo') || '').toUpperCase();

    if (!Number.isNaN(pageParam) && pageParam > 0) {
      this.page = pageParam;
    }


    this.carregar();
  }

  public carregar(): void {
    this.comercialService.listarOrcamentos(this.page, this.limit, this.pesquisa, this.origemTipo, this.inicio, this.fim, ...this.ordenacaoTabela1.parametros).subscribe({
      next: (response) => {
        this.orcamentos.set(response);
        this.totalPages = Math.max(1, Math.ceil(response.total / this.limit));
      },
      error: () => this.toastService.error('Nao foi possivel carregar os orçamentos.')
    });
  }

  public pesquisar(): void {
    if (this.inicio && this.fim && this.inicio > this.fim) {
      this.toastService.error('A data final deve ser igual ou posterior à data inicial.');
      return;
    }
    this.page = 1;
    this.atualizarQueryParams();
    this.carregar();
  }

  public abrirDetalhes(id: number): void {
    this.router.navigate(['/comercial/orcamentos/detalhes', id]);
  }

  public abrirOrcamento(id: number): void {
    this.router.navigate(['/comercial/orcamentos/editar', id]);
  }

  public abrirVendas(): void {
    this.router.navigate(['/comercial/vendas/listar']);
  }

  public mudarTamanho(): void {
    this.preferencia.salvar(this.limit);
    this.page = 1;
    this.atualizarQueryParams();
    this.carregar();
  }

  public irParaPagina(page: number): void {
    if (page < 1 || page > this.totalPages) {
      return;
    }

    this.page = page;
    this.atualizarQueryParams();
    this.carregar();
  }

  public get paginasVisiveis(): number[] {
    if (this.totalPages <= 0) {
      return [];
    }

    const inicio = Math.max(1, Math.min(this.page - 1, this.totalPages - 2));
    const fim = Math.min(this.totalPages, inicio + 2);
    return Array.from({ length: fim - inicio + 1 }, (_, index) => inicio + index);
  }

  private atualizarQueryParams(): void {
    this.router.navigate([], {
      relativeTo: this.activatedRoute,
      queryParams: {
        page: this.page,
        limit: this.limit,
        inicio: this.inicio || null,
        fim: this.fim || null,
        pesquisa: this.pesquisa || null,
        origemTipo: this.origemTipo || null
      },
      replaceUrl: true
    });
  }
}
