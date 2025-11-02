import { CommonModule } from '@angular/common';
import id from '@angular/common/locales/id';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { Equipamento } from '@models/equipamento';
import { ListaEmpresaResponse } from '@models/listaEmpresaResponse';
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
  public equipamento: Equipamento | undefined;
  public listaAtendimentos =  signal<any>({ lista: [], total: 0 });

  public pageHistorico: number = 1;
  public resposta: string = "";
  public excluir: boolean = true;
  public dadosPesquisa: string | undefined;
  public paginacaoHistorico = [{
    numero: 10, descricao: '10 por página'
  },
  {
    numero: 25, descricao: '25 por página'
  },
  {
    numero: 50, descricao: '50 por página'
  }];
  public limitHistorico = 10;
  public totalPagesHistorico: number = 0;

  private id: number = 0;

  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    if (this.id != null && this.id != undefined) {
      ;
      this.carregarEquipamento();
      //this.carregarHistoricoEquipamento(this.id);
    }
  }

  public carregarEquipamento() {
    this.equipamentoService.buscarEquipamentoPorId(this.id).subscribe({
      next: (response: Equipamento) => {
        this.equipamento = response;
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public modalExcluirAtendimento(id: number) {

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

}
