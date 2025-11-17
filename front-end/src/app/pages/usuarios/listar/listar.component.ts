import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ListaLoginsResponse } from '@models/listaLoginsResponse';
import { LoginService } from '@services/login.service';

@Component({
  selector: 'app-listar',
  imports: [CommonModule, FormsModule],
  templateUrl: './listar.component.html',
  styleUrl: './listar.component.css'
})
export class ListarComponent {

  private router = inject(Router);
  private loginService = inject(LoginService);
  public dadosPesquisa: string | undefined;
  public resposta: string = "";
   private token: string = sessionStorage.getItem('token') || '';
  public id: number = 0;
  public excluir: boolean = true;
  public listaLogins = signal<ListaLoginsResponse>({ lista: [], total: 0 });
  public limit = 10;
  public page: number = 1;
  public totalPages: number = 0;
  public paginacao = [{
    numero: 10, descricao: '10 por página'
  },
  {
    numero: 25, descricao: '25 por página'
  },
  {
    numero: 50, descricao: '50 por página'
  }];

  constructor() { }

  ngOnInit(): void {
    this.carregarLogins();
  }

  public carregarLogins() {
    this.loginService.buscarLoginsPorPagina(this.limit, this.page, this.token).subscribe({
      next: (response: ListaLoginsResponse) => {
        this.listaLogins.set(response);
        this.totalPages = Math.ceil(response.total / this.limit);
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

   public buscarLoginsPorAtributo() {
    this.loginService.buscarLoginsPorPagina(this.limit, this.page, this.token).subscribe({
      next: (response: ListaLoginsResponse) => {
        this.listaLogins.set(response);
        this.totalPages = Math.ceil(response.total / this.limit);
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public verificarVazio() {
    if (!this.dadosPesquisa) {
    }
  }

  public mudarTamanho() {
    this.page = 1;
    this.carregarLogins();
  }

  public irParaPagina(pagina: number): void {
    if (pagina >= 1 && pagina <= this.totalPages) {
      this.page = pagina;
      this.carregarLogins();
    }
  }

  public paginaAnterior(): void {
    if (this.page > 1) {
      this.page--;
      this.carregarLogins();
    }
  }

  public proximaPagina(): void {
    if (this.page < this.totalPages) {
      this.page++;
      this.carregarLogins();
    }
  }

  public cadastrarNovo() {
    this.router.navigate([`/usuarios/cadastrar`]);
  }

  public alterarLogin(id: number) {
    this.router.navigate([`/usuarios/cadastrar`],
      { queryParams: { id: id } }
    )
  }

  public modalExcluirLogin(id: number) {
    this.excluir = true;
    this.id = id;
    this.resposta = "Tem certeza que deseja excluir esse login(Essa operação é irreversível)?";
    document.getElementById("botaoModal")?.click();
  }

  public excluirLogin() {
    this.excluir = false;
    this.loginService.excluirLogin(this.id, this.token).subscribe({
      next: (response: any) => {
        this.resposta = "Login excluído com sucesso.";
        this.carregarLogins();
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir o login!";
      },
    });
  }

}
