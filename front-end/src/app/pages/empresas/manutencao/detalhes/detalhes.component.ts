import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Manutencao } from '@models/manutencao';
import { Status } from '@models/status';
import { LoginService } from '@services/login.service';
import { ManutencaoService } from '@services/manutencao.service';
import { StatusPipe } from 'app/pipes/status.pipe';
import { QuillModule } from 'ngx-quill';

@Component({
  selector: 'app-detalhes',
  imports: [CommonModule, FormsModule, StatusPipe, QuillModule],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent {
  private router = inject(Router);
  private manutencaoService = inject(ManutencaoService);
  private activatedRoute = inject(ActivatedRoute);
  private loginService = inject(LoginService);
  public manutencao: Manutencao | undefined;
  private id: number;
  private token: string = sessionStorage.getItem('token') || '';
  public perfil: string = sessionStorage.getItem('perfil') || '';
  public resposta: string = "";
  private id_equipamento: number = 0;
  private id_empresa: number = 0;
  public listaExecutores: Array<any> = [];
  public excluir: boolean = true;
  private idExcluir: number = 0;
  private login: string = "";


  public status_atendimento: Array<Status> = [
    { id: 1, descricao: 'AGUARDANDO ATENDIMENTO' },
    { id: 2, descricao: 'EM ATENDIMENTO' },
    { id: 3, descricao: 'FINALIZADO' },
    { id: 4, descricao: 'CANCELADO' }
  ]

  statusSelecionado: number | null = null;
  public motivo_cancelamento: string = "";

  public mostrarSelecao: boolean = false;

  public quillConfig = {
    toolbar: {
      container: [
        ['bold', 'italic', 'underline'],
        [{ 'size': ['small', false, 'large', 'huge'] }],
        [{ 'list': 'ordered' }, { 'list': 'bullet' }],
        [{ 'align': [] }],
        ['clean']
      ]
    }
  };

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

  public alterarStatusManutencao() {
    this.mostrarSelecao = false;
    if (this.statusSelecionado !== null) {
      if (this.statusSelecionado === 4) {
        this.loginService.buscarPorToken(this.token).subscribe({
          next: (response: any) => {
            this.login = response.nome;
          },
          error: (error: any) => {
            console.log(error);
            this.resposta = "Erro ao localizar o executor!";
          },
        })
        document.getElementById("botaoModalMotivoCancelamento")?.click();
      } else {
        this.motivo_cancelamento = "";
        this.salvarStatusManutencao();
      }
    }
  }

  public salvarStatusManutencao() {
    if (this.statusSelecionado && (this.statusSelecionado > 4 || this.statusSelecionado < 1)) {
      console.log('Erro ao gravar status, status inválido');
    }
    if (this.motivo_cancelamento) {
      const dataAgora = new Intl.DateTimeFormat('pt-BR', {
        day: '2-digit',
        month: '2-digit',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
        hour12: false
      }).format(new Date());
      this.motivo_cancelamento = `${this.motivo_cancelamento}\n\nCancelado por ${this.login} em ${dataAgora}`;
    }
    this.manutencaoService.alterarStatusManutencao(this.id, Number(this.statusSelecionado), this.motivo_cancelamento, this.token).subscribe({
      next: (response: any) => {
        this.carregarManutencaoPorId(this.id);
        this.statusSelecionado = 0;
        this.resposta = "Cancelamento de atendimento efetuado com sucesso!";
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao alterar o status do atendimento!";
      },
    });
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
        { queryParams: { id_empresa: this.id_empresa, aba: 2 } }
      );
    }
  }
}
