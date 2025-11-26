import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Atendimento } from '@models/atendimento';
import { AtendimentoService } from '@services/atendimento.service';

@Component({
  selector: 'app-detalhes',
  imports: [CommonModule],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent {

  private router = inject(Router);
  public atendimentoService = inject(AtendimentoService);
  private activatedRoute = inject(ActivatedRoute);
  private token: string = sessionStorage.getItem('token') || '';
  public atendimento: Atendimento | undefined;
  private id: number;
  private id_empresa: number = 0;
  public perfil: string = "";
  public excluir: boolean = false;
  public resposta: string = "";
  public idExcluir: number = 0;

  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    this.id_empresa = this.activatedRoute.snapshot.queryParamMap.get('id_empresa') as unknown as number;
    if (this.id != null && this.id != undefined) {
      this.carregarAtendimentoPorId(this.id);
    }
  }

  public carregarAtendimentoPorId(id: number) {
    this.atendimentoService.buscarPorId(id, this.token).subscribe({
      next: (response: Atendimento) => {
        this.atendimento = response;
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public alterarAtendimento() {
    this.router.navigate(
      ['/atendimentos/cadastrar/'],
      { queryParams: { id: this.id, id_empresa: this.id } }
    );
  }

  public modalExcluirAtendimento() {
    this.excluir = true;
    this.idExcluir = this.id;
    this.resposta = "Tem certeza que deseja excluir essa atendimento(Essa operação é irreversível)?";
    document.getElementById("botaoModalEmpresa")?.click();
  }

  public excluirAtendimento() {
    this.excluir = false;
    this.atendimentoService.excluirHistoricoAtendimento(this.idExcluir, this.token).subscribe({
      next: (response: any) => {
        this.resposta = "Atendimento excluído com sucesso.";
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir o atendimento!";
      },
    });

    console.log(this.id_empresa);
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro") && this.excluir === false) {
      this.router.navigate([`/empresas/detalhes/${this.id_empresa}`],
        { queryParams: { aba: 3 } }
      )
    }
  }

}
