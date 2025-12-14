import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Manutencao } from '@models/manutencao';
import { ManutencaoService } from '@services/manutencao.service';

@Component({
  selector: 'app-detalhes',
  imports: [CommonModule],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent {
  private router = inject(Router);
  private manutencaoService = inject(ManutencaoService);
  private activatedRoute = inject(ActivatedRoute);
  public manutencao: Manutencao | undefined;
  private id: number;
  private token: string = sessionStorage.getItem('token') || '';
  public resposta: string = "";  
  private id_equipamento: number = 0;
  private id_empresa: number = 0;
  public listaExecutores: Array<any> = [];
  public excluir: boolean = true;  
  private idExcluir: number = 0;

  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    this.id_equipamento = this.activatedRoute.snapshot.queryParamMap.get('id_equipamento') as unknown as number;
    this.id_empresa = this.activatedRoute.snapshot.queryParamMap.get('id_empresa') as unknown as number;
    if (this.id != null && this.id != undefined) {
      this.carregarManutencaoPorId(this.id);
    }
  }

  public carregarManutencaoPorId(id: number) {
    this.manutencaoService.buscarPorId(id, this.token).subscribe({
      next: (response: Manutencao) => {
        this.manutencao = response;
        this.listaExecutores = JSON.parse(response.executores);
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public alterarManutencao() {
    this.router.navigate(
      ['/manutencao/cadastrar'],
      { queryParams: { id_equipamento: this.id_equipamento, id_manutencao: this.id } }
    );
  }

   public modalExcluirManutencao() {
    this.excluir = true;
    this.idExcluir = this.id;
    this.resposta = "Tem certeza que deseja excluir essa equipamento(Essa operação é irreversível)?";
    document.getElementById("botaoModalEmpresa")?.click();

  }

  public excluirManutencao() {
    this.excluir = false;
    this.manutencaoService.excluirManutencao(this.idExcluir, this.token).subscribe({
      next: () => {
        this.resposta = "Manutenção excluída com sucesso.";
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir a manutenção!";
      },
    });
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro") && this.excluir === false) {
      this.router.navigate(
        [`/equipamentos/detalhes/${this.id}`],
        { queryParams: {id_empresa: this.id_empresa, aba: 2 } }
      );
    }
  }
}
