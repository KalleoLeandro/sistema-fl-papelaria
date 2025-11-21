import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { ListaEmpresaResponse } from '@models/listaEmpresaResponse';
import { EmpresasService } from '@services/empresas.service';
import { LoginService } from '@services/login.service';

@Component({
  selector: 'app-listar',
  imports: [CommonModule, FormsModule, RouterLink, RouterLinkActive],
  templateUrl: './listar.component.html',
  styleUrl: './listar.component.css'
})
export class ListarComponent {
  private router = inject(Router);
  private empresaService = inject(EmpresasService);  
  private loginService = inject(LoginService);
  private token: string = sessionStorage.getItem('token') || '';
  public perfil: string = sessionStorage.getItem('perfil') || '';
  public listaEmpresas = signal<ListaEmpresaResponse>({ lista: [], total: 0 });
  public page: number = 1;
  public resposta: string = "";
  public excluir: boolean = true;
  public id: number = 0;
  public dadosPesquisa: string | undefined;
  public paginacao = [{
    numero: 10, descricao: '10 por página'
  },
  {
    numero: 25, descricao: '25 por página'
  },
  {
    numero: 50, descricao: '50 por página'
  }];
  public limit = 10;
  public totalPages: number = 0;

  ngOnInit(): void {
    this.loginService.getPerfil(this.token).subscribe({
      next: (response) => {
        this.perfil = response.role;
      },
      error: (error) => {
        console.log(error);
      }
    })
    this.carregarEmpresas();
  }

  public alterarEmpresa(id: number) {
    this.router.navigate([`/empresas/cadastrar/${id}`]);
  }

  public modalExcluirEmpresa(id: number) {
    this.excluir = true;
    this.id = id;
    this.resposta = "Tem certeza que deseja excluir essa empresa(Essa operação é irreversível)?";
    document.getElementById("botaoModal")?.click();
  }

  public excluirEmpresa() {
    this.excluir = false;
    this.empresaService.excluirEmpresa(this.id, this.token).subscribe({
      next: (response: any) => {
        this.resposta = "Empresa excluída com sucesso.";
        this.carregarEmpresas();
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir o usuário!";
      },
    });

  }

  public carregarEmpresas(): void {
    !this.dadosPesquisa ? this.empresaService.buscarEmpresasPorPagina(this.page, this.limit, this.token).subscribe({
      next: (response: ListaEmpresaResponse) => {
        this.listaEmpresas.set(response);
        this.totalPages = Math.ceil(response.total / this.limit);
      },
      error: (error: any) => {
        console.log(error);
      },
    }) :
      this.empresaService.buscarEmpresasPorPaginaENome(this.page, this.limit, this.dadosPesquisa || '', this.token).subscribe({
        next: (response: ListaEmpresaResponse) => {
          this.listaEmpresas.set(response);
          this.totalPages = Math.ceil(response.total / this.limit);
        },
        error: (error: any) => {
          console.log(error);
        }
      })
  }


  public cadastrarNovo() {
    this.router.navigate([`/empresas/cadastrar`]);
  }

  public verificarVazio() {
    if (!this.dadosPesquisa) {
      this.carregarEmpresas();
    }
  }

  public mudarTamanho() {
    this.page = 1;
    this.carregarEmpresas();
  }

  public irParaPagina(pagina: number): void {
    if (pagina >= 1 && pagina <= this.totalPages) {
      this.page = pagina;
      this.carregarEmpresas();
    }
  }

  public paginaAnterior(): void {
    if (this.page > 1) {
      this.page--;
      this.carregarEmpresas();
    }
  }

  public proximaPagina(): void {
    if (this.page < this.totalPages) {
      this.page++;
      this.carregarEmpresas();
    }
  }
}
