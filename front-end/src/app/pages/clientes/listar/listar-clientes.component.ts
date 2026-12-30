import { PreferenciaPaginacao } from '../../../shared/preferencia-paginacao';
import { CodigoInternoPipe } from '@utils/codigo';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../shared/ordenacao-tabela';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { CommonModule } from '@angular/common';
import { Component, OnDestroy, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { Empresa } from '@models/empresa';
import { ListaEmpresaResponse } from '@models/listaEmpresaResponse';
import { EmpresasService, SituacaoContrato } from '@services/empresas.service';
import { LoginService } from '@services/login.service';
import { ToastService } from '@services/toast.service';
import { Subscription } from 'rxjs';
import { getHttpErrorMessage } from 'app/utils/http-error.util';

@Component({
  selector: 'app-listar-clientes',
  standalone: true,
  imports: [CodigoInternoPipe, CabecalhoOrdenavelComponent, CommonModule, FormsModule, RouterLink, RouterLinkActive, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule],
  templateUrl: './listar-clientes.component.html',
  styleUrl: './listar-clientes.component.css'
})
export class ListarClientesComponent implements OnDestroy {
  readonly ordenacao = new OrdenacaoTabela(() => { this.carregarPagina(1); });
  private readonly acompanhar = atualizacaoDaTela();
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  public readonly listarContratos = this.activatedRoute.snapshot.data?.['contratos'] === true;
  public situacaoContrato: SituacaoContrato = 'ativos';
  private empresaService = inject(EmpresasService);
  private loginService = inject(LoginService);
  private toastService = inject(ToastService);

  public perfil: string = sessionStorage.getItem('perfil') || '';
  public resposta = '';
  public excluir = true;
  public id = 0;
  public dadosPesquisa: string | undefined;
  public paginacao = [
    { numero: 10, descricao: '10 por página' },
    { numero: 25, descricao: '25 por página' },
    { numero: 50, descricao: '50 por página' }
  ];

  private readonly preferencia = new PreferenciaPaginacao(this.listarContratos ? 'contratos' : 'clientes');
  public limit = 10;
  public totalPages = 0;
  public totalItens = 0;
  public paginaAtual = 1;
  private timerPesquisa: ReturnType<typeof setTimeout> | null = null;
  private consultaPagina?: Subscription;

  public pagina = signal<ListaEmpresaResponse>({ lista: [], total: 0 });

  ngOnInit(): void {
    this.acompanhar(['clientes', 'vendas', 'empresa'], () => this.carregarClientes());

    const pageParam = Number(this.activatedRoute.snapshot.queryParamMap.get('page'));
    this.limit = this.preferencia.ler(this.activatedRoute.snapshot.queryParamMap.get('limit'));
    const situacao = this.activatedRoute.snapshot.queryParamMap.get('situacao');
    if (this.listarContratos && (situacao === 'encerrados' || situacao === 'ambos')) {
      this.situacaoContrato = situacao;
    }

    if (!Number.isNaN(pageParam) && pageParam > 0) {
      this.paginaAtual = pageParam;
    }


    this.loginService.getPerfil().subscribe({
      next: (response) => {
        this.perfil = response.role;
      },
      error: (error) => {
        console.log(error);
      }
    });

    this.carregarPagina(this.paginaAtual);
  }

  public get podeVoltar(): boolean {
    return this.paginaAtual > 1;
  }

  public get podeAvancar(): boolean {
    return this.paginaAtual < this.totalPages;
  }

  public get paginasVisiveis(): number[] {
    if (this.totalPages <= 0) {
      return [];
    }

    const inicio = Math.max(1, Math.min(this.paginaAtual - 2, this.totalPages - 4));
    const quantidade = Math.min(5, this.totalPages);
    return Array.from({ length: quantidade }, (_, index) => inicio + index);
  }

  public isPaginaAtiva(pagina: number): boolean {
    return pagina === this.paginaAtual;
  }

  public rotuloPagina(pagina: number): string {
    return `${pagina}`;
  }

  public alterarCliente(id: number): void {
    this.router.navigate([`/clientes/cadastrar/${id}`]);
  }

  public modalExcluirEmpresa(id: number): void {
    if (!window.confirm('Tem certeza que deseja excluir essa empresa? Essa operação é irreversível.')) {
      return;
    }

    this.id = id;
    this.excluirEmpresa();
  }

  public excluirEmpresa(): void {
    this.empresaService.excluirEmpresa(this.id).subscribe({
      next: () => {
        this.toastService.success('Empresa excluída com sucesso.');
        this.carregarPagina(this.paginaAtual);
      },
      error: (error: any) => {
        this.toastService.error(getHttpErrorMessage(error, 'Erro ao excluir a empresa!'));
      }
    });
  }

  public carregarClientes(): void {
    this.atualizarQueryParams(1);
    this.carregarPagina(1);
  }

  public cadastrarNovo(): void {
    this.router.navigate([`/clientes/cadastrar`]);
  }

  public pesquisarAoDigitar(): void {
    if (this.timerPesquisa) {
      clearTimeout(this.timerPesquisa);
    }

    this.timerPesquisa = setTimeout(() => {
      this.dadosPesquisa = this.dadosPesquisa?.trim() || undefined;
      this.atualizarQueryParams(1);
      this.carregarPagina(1);
    }, 350);
  }

  public ngOnDestroy(): void {
    this.consultaPagina?.unsubscribe();
    if (this.timerPesquisa) {
      clearTimeout(this.timerPesquisa);
    }
  }

  public mudarTamanho(): void {
    this.preferencia.salvar(this.limit);
    this.atualizarQueryParams(1);
    this.carregarPagina(1);
  }

  public paginaAnterior(): void {
    if (!this.podeVoltar) {
      return;
    }

    const pagina = this.paginaAtual - 1;
    this.atualizarQueryParams(pagina);
    this.carregarPagina(pagina);
    this.rolarParaTopo();
  }

  public proximaPagina(): void {
    if (!this.podeAvancar) {
      return;
    }

    const pagina = this.paginaAtual + 1;
    this.atualizarQueryParams(pagina);
    this.carregarPagina(pagina);
    this.rolarParaTopo();
  }

  public irParaPagina(pagina: number): void {
    if (pagina < 1 || pagina > this.totalPages) {
      return;
    }

    this.atualizarQueryParams(pagina);
    this.carregarPagina(pagina);
    this.rolarParaTopo();
  }

  public linkCliente(item: Empresa): any[] {
    return item.tipo_pessoa === 'f'
      ? ['/clientes/detalhes', item.id]
      : ['/empresas/detalhes', item.id];
  }

  public queryParamsCliente(item: Empresa): Record<string, string> | null {
    return item.tipo_pessoa === 'f' ? { tipo: 'f' } : null;
  }

  public trackCliente(_: number, item: Empresa): string {
    return `${item.tipo_pessoa}-${item.id || _}`;
  }

  private carregarPagina(paginaSolicitada: number): void {
    this.consultaPagina?.unsubscribe();
    this.consultaPagina = this.buscarPagina(paginaSolicitada).subscribe({
      next: (resultado) => {
        this.pagina.set(resultado);
        this.totalItens = resultado.total;
        this.totalPages = Math.ceil((resultado.total || 0) / this.limit);
        const paginaAjustada = this.ajustarPaginaAoTotal(paginaSolicitada);

        if (paginaAjustada !== paginaSolicitada) {
          this.carregarPagina(paginaAjustada);
          return;
        }
        this.paginaAtual = paginaAjustada;
      },
      error: (error: any) => {
        console.log(error);
        this.pagina.set({ lista: [], total: 0 });
        this.totalItens = 0;
        this.totalPages = 0;
      }
    });
  }

  private buscarPagina(page: number) {
    if (this.listarContratos) {
      return this.empresaService.buscarContratos(page, this.limit, this.situacaoContrato, this.dadosPesquisa ?? '', ...this.ordenacao.parametros);
    }

    return !this.dadosPesquisa
      ? this.empresaService.buscarEmpresasPorPagina(page, this.limit, ...this.ordenacao.parametros)
      : this.empresaService.buscarEmpresasPorPaginaENome(page, this.limit, this.dadosPesquisa || '', ...this.ordenacao.parametros);
  }

  private rolarParaTopo(): void {
    const container = document.querySelector('.main-content');
    if (container instanceof HTMLElement) {
      container.scrollTo({ top: 0, behavior: 'smooth' });
      return;
    }

    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  private atualizarQueryParams(page: number): void {
    this.router.navigate([], {
      relativeTo: this.activatedRoute,
      queryParams: {
        page,
        limit: this.limit,
        ...(this.listarContratos && this.situacaoContrato !== 'ativos' ? { situacao: this.situacaoContrato } : {})
      },
      replaceUrl: true
    });
  }

  private ajustarPaginaAoTotal(page: number): number {
    if (this.totalPages <= 0) {
      return 1;
    }

    return Math.min(Math.max(1, page), this.totalPages);
  }
}
