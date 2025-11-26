import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { Equipamento } from '@models/equipamento';
import { ListaManutencaoResponse } from '@models/listaManutencaoResponse';
import { ManutencaoService } from '@services/manutencao.service';
import { EquipamentoService } from '@services/equipamento.service';
import * as  bootstrap from 'bootstrap';


@Component({
  selector: 'app-detalhes',
  imports: [CommonModule, FormsModule],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent implements OnInit {

  private router = inject(Router);
  private equipamentoService = inject(EquipamentoService);
  private manutencaoService = inject(ManutencaoService);
  private activatedRoute = inject(ActivatedRoute);
  public equipamento: Equipamento | undefined;
  public listaManutencao = signal<ListaManutencaoResponse>({ lista: [], total: 0 });
  public idEquipamento: number = 0;
  public pageHistorico: number = 1;
  public resposta: string = "";
  private token: string = sessionStorage.getItem('token') || '';
  private id_empresa: number = 0;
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
  private idExcluir: number = 0;

  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    this.id_empresa = this.activatedRoute.snapshot.queryParamMap.get('id_empresa') as unknown as number;
    if (this.id != null && this.id != undefined) {
      this.carregarEquipamento();
      this.carregarHistoricoEquipamento(this.id);
    }
  }

  ngOnInit() {
    this.activatedRoute.queryParams.subscribe(params => {
      const aba = Number(params['aba']) || 1;
      this.ativarAba(aba);
    });
  }

  public ativarAba(numero: number) {
    const abaId = `tab${numero}`;
    const abaEl = document.getElementById(abaId);

    if (abaEl) {
      const tab = new bootstrap.Tab(abaEl);
      tab.show();
    }
  }

  public carregarEquipamento() {
    this.equipamentoService.buscarEquipamentoPorId(this.id, this.token).subscribe({
      next: (response: Equipamento) => {
        this.equipamento = response;
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public carregarHistoricoEquipamento(id: number) {
    this.idEquipamento = id;
    this.manutencaoService.buscarManutencoesPorPagina(this.pageHistorico, this.limitHistorico, id, this.token).subscribe({
      next: (response: ListaManutencaoResponse) => {
        this.listaManutencao.set(response);
        this.totalPagesHistorico = Math.ceil(response.total / this.limitHistorico);
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public alterarEquipamento() {
    this.router.navigate(
      ['/equipamentos/cadastrar'],
      { queryParams: { id_empresa: this.equipamento?.id_empresa, id: this.id } }
    );
  }

  public modalExcluirEquipamento() {
    this.excluir = true;
    this.idExcluir = this.id;
    this.resposta = "Tem certeza que deseja excluir essa equipamento(Essa operação é irreversível)?";
    document.getElementById("botaoModal")?.click();
  }

  public excluirEquipamento() {
    this.excluir = false;
    this.equipamentoService.excluirEquipamento(this.idExcluir, this.token).subscribe({
      next: (response: any) => {
        this.resposta = "Equipamento excluído com sucesso.";
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir o equipamento!";
      },
    });
  }

  public modalExcluirManutencao(id: number) {
    this.excluir = true;
    this.idExcluir = id;
    this.resposta = "Tem certeza que deseja excluir essa equipamento(Essa operação é irreversível)?";
    document.getElementById("botaoModal")?.click();

  }

  public excluirManutencao() {
    this.excluir = false;
    this.manutencaoService.excluirManutencao(this.idExcluir, this.token).subscribe({
      next: () => {
        this.resposta = "Manutenção excluída com sucesso.";
        this.carregarHistoricoEquipamento(this.idEquipamento);
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir a manutenção!";
      },
    });
  }

  public alterarHistoricoManutencao(id: number) {
    this.router.navigate(
      ['/manutencao/cadastrar'],
      { queryParams: { id_equipamento: this.id, id_manutencao: id } }
    );
  }

  public detalharManutencao(id: number) {
    this.router.navigate([`/manutencao/detalhes/${id}`],
      { queryParams: {id_equipamento: this.id, id_empresa: this.id_empresa}}
    );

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

  public cadastrarNovaManutencao() {
    this.router.navigate([`/manutencao/cadastrar`], { queryParams: { id_equipamento: this.id } });
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro")) {
      this.router.navigate(
        [`/empresas/detalhes/${this.id_empresa}`],
        { queryParams: { aba: 2 } }
      );
    }
  }

}
