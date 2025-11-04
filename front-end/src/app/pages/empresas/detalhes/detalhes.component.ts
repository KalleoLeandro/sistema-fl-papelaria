import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, ActivatedRoute, RouterLink, RouterLinkActive } from '@angular/router';
import { Empresa } from '@models/empresa';
import { ListaAtendimentoResponse } from '@models/listaAtendimentoResponse';
import { ListaEquipamementoResponse } from '@models/listaEquipamentoResponse';
import { AtendimentoService } from '@services/atendimento.service';
import { EmpresasService } from '@services/empresas.service';
import { EquipamentoService } from '@services/equipamento.service';

@Component({
  selector: 'app-detalhes',
  imports: [CommonModule, FormsModule, RouterLink, RouterLinkActive],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent {

  private router = inject(Router);
  private equipamentoService = inject(EquipamentoService);
  private activatedRoute = inject(ActivatedRoute);
  private empresaService = inject(EmpresasService);
  private atendimentoService = inject(AtendimentoService);
  public excluir: boolean = true;
  public resposta: string = "";
  public empresa: Empresa | undefined;
  public dadosInfra: string | undefined;
  public page: number = 1;
  public pageHistorico: number = 1;
  public listaEquipamentos = signal<ListaEquipamementoResponse>({ lista: [], total: 0 });
  public listaAtendimentos = signal<ListaAtendimentoResponse>({ lista: [], total: 0 });
  public listaHistorico = signal<any>({ lista: [], total: 0 });
  public paginacao = [{
    numero: 10, descricao: '10 por página'
  },
  {
    numero: 25, descricao: '25 por página'
  },
  {
    numero: 50, descricao: '50 por página'
  }];
  public paginacaoHistorico = [{
    numero: 10, descricao: '10 por página'
  },
  {
    numero: 25, descricao: '25 por página'
  },
  {
    numero: 50, descricao: '50 por página'
  }];
  public limit = 10;
  public limitHistorico = 10;
  public totalPages: number = 0;
  public totalPagesHistorico: number = 0;


  private id: number = 0;

  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    if (this.id != null && this.id != undefined) {
      this.carregarEmpresa();
      this.carregarEquipamentos();
      this.carregarHistoricoAtendimentos();
    }
  }

  public carregarEmpresa() {
    this.empresaService.buscarPorId(this.id).subscribe({
      next: (response) => {
        this.dadosInfra = response.infraestrutura;
        this.empresa = response;
      },
      error: (error) => {
        console.log(error);
      }
    })
  }

  public carregarEquipamentos() {
    this.equipamentoService.buscarEquipamentosPorPagina(this.page, this.limit, this.id).subscribe({
      next: (response: ListaEquipamementoResponse) => {
        this.listaEquipamentos.set(response);
        this.totalPages = Math.ceil(response.total / this.limit);
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public carregarHistoricoAtendimentos() {
    this.atendimentoService.buscarAtendimentosPorPagina(this.page, this.limit, this.id).subscribe({
      next: (response: ListaAtendimentoResponse) => {
        this.listaAtendimentos.set(response);
        this.totalPagesHistorico = Math.ceil(response.total / this.limit);
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public salvarDadosInfra() {
    if (this.dadosInfra) {
      this.empresaService.salvarDadosInfra(this.dadosInfra, this.id).subscribe({
        next: (response) => {
          this.resposta = "Dados salvos com sucesso!";
          document.getElementById("botaoModal")?.click();
        },
        error: (error) => {
          console.log(error);
        }
      });
    }
  }

  public alterarEquipamento(id: number) {

  }

  public modalExcluirequipamento(id: number) {
    this.excluir = false;
  }

  public cadastrarNovoEquipamento() {
    this.router.navigate(
      ['/equipamentos/cadastrar'],
      { queryParams: { id_empresa: this.id } }
    );
  }

  public cadastrarNovoAtendimento() {
    this.router.navigate(
      ['/atendimentos/cadastrar'],
      { queryParams: { id_empresa: this.id } }
    );
  }

  public irParaPagina(pagina: number): void {
    if (pagina >= 1 && pagina <= this.totalPages) {
      this.page = pagina;
      this.carregarEquipamentos();
    }
  }

  public paginaAnterior(): void {
    if (this.page > 1) {
      this.page--;
      this.carregarEquipamentos();
    }
  }

  public proximaPagina(): void {
    if (this.page < this.totalPages) {
      this.page++;
      this.carregarEquipamentos();
    }
  }

  public mudarTamanho() {
    this.page = 1;
    this.carregarEquipamentos();
  }

  public modalExcluirEquipamento(id: number) {
    this.excluir = true;
    this.id = id;
    this.resposta = "Tem certeza que deseja excluir essa empresa(Essa operação é irreversível)?";
    document.getElementById("botaoModal")?.click();
  }

  public detalharAtendimento(id: number) {
     this.router.navigate([`/atendimentos/detalhes/${id}`]);
  }

  public mudarTamanhoHistorico() {
    this.pageHistorico = 1;
    //this.carregarEmpresas();
  }

  public irParaPaginaHistorico(pagina: number): void {
    if (pagina >= 1 && pagina <= this.totalPagesHistorico) {
      this.pageHistorico = pagina;
      //this.carregarEmpresas();
    }
  }

  public paginaAnteriorHistorico(): void {
    if (this.pageHistorico > 1) {
      this.pageHistorico--;
      //this.carregarEmpresas();
    }
  }

  public proximaPaginaHistorico(): void {
    if (this.pageHistorico < this.totalPagesHistorico) {
      this.pageHistorico++;
      //this.carregarEmpresas();
    }
  }

  public modalExcluirHistorico(id: number) {
    this.excluir = false;
  }
}
