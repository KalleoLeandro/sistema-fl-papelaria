import { PreferenciaPaginacao } from '../../../shared/preferencia-paginacao';
import { CodigoInternoPipe } from '@utils/codigo';
import { PesquisaCatalogoComponent } from '@components/pesquisa-catalogo.component';
import { Subscription } from 'rxjs';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../shared/ordenacao-tabela';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { CommonModule, CurrencyPipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Router } from '@angular/router';
import { ListaPaginada } from '@models/lista-paginada';
import { ServicoComercial } from '@models/servico-comercial';
import { ServicoComercialService } from '@services/servico-comercial.service';
import { ToastService } from '@services/toast.service';

@Component({
  selector: 'app-servicos-listar',
  imports: [CodigoInternoPipe, PesquisaCatalogoComponent, CabecalhoOrdenavelComponent, CommonModule, FormsModule, CurrencyPipe, MatButtonModule, MatFormFieldModule, MatSelectModule],
  templateUrl: './listar.component.html',
  styleUrl: './listar.component.css'
})
export class ListarComponent implements OnInit {
  readonly ordenacaoTabela1 = new OrdenacaoTabela(() => { this.page = 1; this.atualizarQueryParams(); this.carregar(); });

  private readonly acompanhar = atualizacaoDaTela();
  private readonly router = inject(Router);
  private readonly activatedRoute = inject(ActivatedRoute);
  private readonly servicoService = inject(ServicoComercialService);
  private readonly toastService = inject(ToastService);

  public readonly servicos = signal<ListaPaginada<ServicoComercial>>({ lista: [], total: 0 });
  public paginacao = [
    { numero: 10, descricao: '10 por pagina' },
    { numero: 25, descricao: '25 por pagina' },
    { numero: 50, descricao: '50 por pagina' }
  ];
  private readonly preferencia = new PreferenciaPaginacao('servicos');
  public limit = 10;
  public page = 1;
  public totalPages = 0;
  public pesquisa = '';
  private consulta?: Subscription;
  private readonly destroyRef = inject(DestroyRef);

  ngOnInit(): void {
    this.acompanhar(['servicos'], () => this.carregar());

    this.destroyRef.onDestroy(() => this.consulta?.unsubscribe());
    this.pesquisa = this.activatedRoute.snapshot.queryParamMap.get('pesquisa') ?? '';
    const pageParam = Number(this.activatedRoute.snapshot.queryParamMap.get('page'));
    this.limit = this.preferencia.ler(this.activatedRoute.snapshot.queryParamMap.get('limit'));

    if (!Number.isNaN(pageParam) && pageParam > 0) {
      this.page = pageParam;
    }


    this.carregar();
  }

  public pesquisar(termo: string): void {
    this.pesquisa = termo;
    this.page = 1;
    this.atualizarQueryParams();
    this.carregar();
  }

  public carregar(): void {
    this.consulta?.unsubscribe();
    this.consulta = this.servicoService.listar(this.page, this.limit, this.pesquisa, ...this.ordenacaoTabela1.parametros).subscribe({
      next: (response) => {
        this.servicos.set(response);
        this.totalPages = Math.max(1, Math.ceil(response.total / this.limit));
      },
      error: () => this.toastService.error('Nao foi possivel carregar os serviços.')
    });
  }

  public cadastrarNovo(): void {
    this.router.navigate(['/servicos/cadastrar']);
  }

  public editar(codigo: string): void {
    this.router.navigate(['/servicos/codigo', codigo]);
  }

  public excluir(codigo: string): void {
    const confirmou = window.confirm('Deseja excluir este serviço?');
    if (!confirmou) {
      return;
    }

    this.servicoService.excluir(Number(codigo)).subscribe({
      next: () => {
        this.toastService.success('Serviço excluido com sucesso.');
        this.carregar();
      },
      error: () => this.toastService.error('Nao foi possivel excluir o serviço.')
    });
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
      queryParams: { page: this.page, limit: this.limit, pesquisa: this.pesquisa || null },
      replaceUrl: true
    });
  }
}
