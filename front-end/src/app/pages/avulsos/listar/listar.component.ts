import { CommonModule, CurrencyPipe, DecimalPipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { ListaAvulsoResponse } from '@models/listaAvulsoResponse';
import { AvulsoService } from '@services/avulso.service';
import { FlatpickrModule } from 'angularx-flatpickr';
import { StatusPipe } from 'app/pipes/status.pipe';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { NgxMaskDirective } from 'ngx-mask';

@Component({
  selector: 'app-listar',
  imports: [CommonModule, FormsModule, CurrencyPipe,RouterLink, RouterLinkActive, NgxMaskDirective, FlatpickrModule, StatusPipe],
  templateUrl: './listar.component.html',
  styleUrl: './listar.component.css'
})
export class ListarComponent implements OnInit {
  private router = inject(Router);
  private avulsoService = inject(AvulsoService);
  private token: string = sessionStorage.getItem('token') || '';
  public dadosPesquisa: string | undefined;
  public resposta: string = "";
  public id: number = 0;
  public excluir: boolean = true;
  public listaAvulsos = signal<ListaAvulsoResponse>({ lista: [], total: 0 });
  public limit = 10;
  public page: number = 1;
  public totalPages: number = 0;
  public atributo = [{
    nome: 'nome', descricao: 'Nome'
  },
  {
    nome: 'cpf', descricao: 'CPF'
  },
  {
    nome: 'cnpj', descricao: 'CNPJ'
  },
  {
    nome: 'data_inicio', descricao: 'Data Início'
  }
  ];
  public tipo_consulta: string = this.atributo[0]?.nome || '';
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
    this.carregarHistoricoAvulsos();
  }

  public carregarHistoricoAvulsos() {
    !this.dadosPesquisa ?
      this.avulsoService.buscarAvulsosPorPagina(this.page, this.limit, this.token).subscribe({
        next: (response: ListaAvulsoResponse) => {
          this.listaAvulsos.set(response);
          this.totalPages = Math.ceil(response.total / this.limit);
        },
        error: (error: any) => {
          console.log(error);
        },
      }) :
      this.avulsoService.buscarAvulsosAtributoEPorPagina(this.page, this.limit, this.dadosPesquisa, this.token).subscribe({
        next: (response: ListaAvulsoResponse) => {
          this.listaAvulsos.set(response);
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

  public limparPesquisa() {
    this.dadosPesquisa = '';
  }

  public mudarTamanho() {
    this.page = 1;
    this.carregarHistoricoAvulsos();
  }

  public irParaPagina(pagina: number): void {
    if (pagina >= 1 && pagina <= this.totalPages) {
      this.page = pagina;
      this.carregarHistoricoAvulsos();
    }
  }

  public paginaAnterior(): void {
    if (this.page > 1) {
      this.page--;
      this.carregarHistoricoAvulsos();
    }
  }

  public proximaPagina(): void {
    if (this.page < this.totalPages) {
      this.page++;
      this.carregarHistoricoAvulsos();
    }
  }

  public cadastrarNovo() {
    this.router.navigate([`/avulsos/cadastrar`]);
  }

  public alterarAvulso(id: number) {
    this.router.navigate([`/avulsos/cadastrar`],
      { queryParams: { id: id } }
    )
  }

  public modalExcluirAvulso(id: number) {
    this.excluir = true;
    this.id = id;
    this.resposta = "Tem certeza que deseja excluir esse atendimento(Essa operação é irreversível)?";
    document.getElementById("botaoModal")?.click();
  }

  public excluirAvulso() {
    this.excluir = false;
    this.avulsoService.excluirAvulso(this.id, this.token).subscribe({
      next: (response: any) => {
        this.resposta = "Atendimento avulso excluído com sucesso.";
        this.carregarHistoricoAvulsos();
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir o atendimento avulso!";
      },
    });
  }

  formatarExecutores(json: string): string {
    try {
      const executores = JSON.parse(json);
      return executores.map((e: any) => e.nome).join(', ');
    } catch {
      return '';
    }
  }
}
