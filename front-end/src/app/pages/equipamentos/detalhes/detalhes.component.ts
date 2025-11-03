import { CommonModule } from '@angular/common';
import id from '@angular/common/locales/id';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { Atendimento } from '@models/atendimento';
import { Equipamento } from '@models/equipamento';
import { ListaAtendimentoResponse } from '@models/listaAtendimentoResponse';
import { AtendimentosService } from '@services/atendimentos.service';
import { EquipamentoService } from '@services/equipamento.service';


@Component({
  selector: 'app-detalhes',
  imports: [CommonModule, FormsModule],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent {

  private router = inject(Router);
  private equipamentoService = inject(EquipamentoService);
  private atendimentosService = inject(AtendimentosService);
  private activatedRoute = inject(ActivatedRoute);
  public equipamento: Equipamento | undefined;
  public listaAtendimentos = signal<ListaAtendimentoResponse>({ lista: [], total: 0 });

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
      this.carregarEquipamento();
      this.carregarHistoricoEquipamento(this.id);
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

  public carregarHistoricoEquipamento(id: number) {
    this.atendimentosService.buscarAtendimentosPorPagina(this.pageHistorico, this.limitHistorico, id).subscribe({
      next: (response: ListaAtendimentoResponse) => {
        this.listaAtendimentos.set(response);
        this.totalPagesHistorico = Math.ceil(response.total / this.limitHistorico);
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public modalExcluirAtendimento(id: number) {

  }

  public detalharAtendimento(id: number) {
    this.router.navigate([`/atendimentos/detalhes/${id}`]);

  }

  public mudarTamanhoHistorico() {
    this.pageHistorico = 1;
    this.carregarHistoricoEquipamento(this.id);
  }

  public irParaPaginaHistorico(pagina: number): void {
    if (pagina >= 1 && pagina <= this.totalPagesHistorico) {
      this.pageHistorico = pagina;
      this.carregarHistoricoEquipamento(this.id);
    }
  }

  public paginaAnteriorHistorico(): void {
    if (this.pageHistorico > 1) {
      this.pageHistorico--;
      this.carregarHistoricoEquipamento(this.id);
    }
  }

  public proximaPaginaHistorico(): void {
    if (this.pageHistorico < this.totalPagesHistorico) {
      this.pageHistorico++;
      this.carregarHistoricoEquipamento(this.id);
    }
  }

  public cadastrarNovoAtendimento() {
    this.router.navigate([`/atendimentos/cadastrar/${this.id}`]);

  }

}
