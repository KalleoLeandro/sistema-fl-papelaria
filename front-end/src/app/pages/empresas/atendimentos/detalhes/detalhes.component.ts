import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, OnDestroy, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { FormSubmitLoaderComponent } from '@components/form-submit-loader/form-submit-loader.component';
import { Atendimento } from '@models/atendimento';
import { Status } from '@models/status';
import { AtendimentoService } from '@services/atendimento.service';
import { ComercialService } from '@services/comercial.service';
import { LoginService } from '@services/login.service';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { PdfExportService } from '@services/pdf-export.service';
import { ToastService } from '@services/toast.service';
import { getHttpErrorMessage } from '@utils/http-error.util';
import { StatusPipe } from 'app/pipes/status.pipe';
import { QuillModule } from 'ngx-quill';

@Component({
  selector: 'app-detalhes',
  imports: [CommonModule, FormsModule, StatusPipe, QuillModule, MatButtonModule, FormSubmitLoaderComponent],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent implements AfterViewInit, OnDestroy {

  private router = inject(Router);
  public atendimentoService = inject(AtendimentoService);
  private activatedRoute = inject(ActivatedRoute);
  private loginService = inject(LoginService);
  private navigationHistoryService = inject(NavigationHistoryService);
  private pdfExportService = inject(PdfExportService);
  private comercialService = inject(ComercialService);
  private toastService = inject(ToastService);
  private login: string = "";
  public atendimento: Atendimento | undefined;
  private id: number;
  private id_empresa: number = 0;
  public perfil: string = "";
  public excluir: boolean = false;
  public resposta: string = "";
  public idExcluir: number = 0;
  public listaExecutores: Array<any> = [];
  private movedModals: Array<{ element: HTMLElement; parent: ParentNode; nextSibling: Node | null }> = [];

  statusSelecionado: number | null = null;
  public motivo_cancelamento: string = "";

  public status_atendimento: Array<Status> = [
    { id: 1, descricao: 'AGUARDANDO ATENDIMENTO' },
    { id: 5, descricao: 'AGENDADO' },
    { id: 2, descricao: 'EM ATENDIMENTO' },
    { id: 6, descricao: 'CONCLUÍDO' },
    { id: 3, descricao: 'FINALIZADO' },
    { id: 4, descricao: 'CANCELADO' }
  ]

  public mostrarSelecao: boolean = false;
  public exportandoPdf = false;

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
    this.id_empresa = this.activatedRoute.snapshot.queryParamMap.get('id_empresa') as unknown as number;
    if (this.id != null && this.id != undefined) {
      this.carregarAtendimentoPorId(this.id);
    }
  }

  ngAfterViewInit(): void {
    this.moverModaisParaBody(['modalConfirmacaoEmpresa', 'modalMotivoCancelamento']);
  }

  ngOnDestroy(): void {
    this.restaurarModais();
  }

  public carregarAtendimentoPorId(id: number) {
    this.atendimentoService.buscarPorId(id).subscribe({
      next: (response: Atendimento) => {
        this.atendimento = response;
        this.listaExecutores = JSON.parse(response.executores);
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public abrirOs(){if(this.atendimento?.id_os)this.router.navigate(['/avulsos/detalhes',this.atendimento.id_os]);}

  public alterarAtendimento() {
    this.router.navigate(
      ['/atendimentos/cadastrar/'],
      { queryParams: { id: this.id, id_empresa: this.id_empresa } }
    );
  }

  public abrirFluxoComercial() {
    this.comercialService.criarOrcamento({
      origem_tipo: 'ATENDIMENTO',
      origem_id: this.id
    }).subscribe({
      next: (response) => {
        if (response.status === 'REJEITADO') {
          const confirmou = window.confirm('Ja existe uma ordem rejeitada para este atendimento. Deseja reabrir essa ordem?');
          if (!confirmou) {
            return;
          }

          this.comercialService.reabrirOrcamento({ id_orcamento: response.id }).subscribe({
            next: (orcamentoReaberto) => {
              this.router.navigate(['/comercial/orcamento'], {
                queryParams: { origemTipo: 'ATENDIMENTO', origemId: this.id, orcamentoId: orcamentoReaberto.id }
              });
            },
            error: (error) => {
              this.toastService.error(getHttpErrorMessage(error, 'Nao foi possivel reabrir o orcamento.'));
            }
          });
          return;
        }

        this.router.navigate(['/comercial/orcamento'], {
          queryParams: { origemTipo: 'ATENDIMENTO', origemId: this.id, orcamentoId: response.id }
        });
      },
      error: (error) => {
        this.toastService.error(getHttpErrorMessage(error, 'Nao foi possivel abrir o orcamento.'));
      }
    });
  }

  public modalExcluirAtendimento() {
    this.excluir = true;
    this.idExcluir = this.id;
    this.resposta = "Tem certeza que deseja excluir essa atendimento(Essa operaÃ§Ã£o Ã© irreversÃ­vel)?";
    document.getElementById("botaoModalEmpresa")?.click();
  }

  public excluirAtendimento() {
    this.excluir = false;
    this.atendimentoService.excluirHistoricoAtendimento(this.idExcluir).subscribe({
      next: (response: any) => {
        this.resposta = "Atendimento excluÃ­do com sucesso.";
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir o atendimento!";
      },
    });

    console.log(this.id_empresa);
  }

  public alterarStatusAtendimento() {
    this.mostrarSelecao = false;
    if (this.statusSelecionado !== null) {
      if (this.statusSelecionado === 4) {
        this.loginService.buscarPorToken().subscribe({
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
        this.salvarStatusAtendimento();
      }
    }
  }

  public salvarStatusAtendimento() {
    if (this.statusSelecionado && (this.statusSelecionado > 4 || this.statusSelecionado < 1)) {
      console.log('Erro ao gravar status, status invÃ¡lido');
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
    this.atendimentoService.alterarStatusAtendimento(this.id, Number(this.statusSelecionado), this.motivo_cancelamento).subscribe({
      next: (response: any) => {
        this.carregarAtendimentoPorId(this.id);
        this.statusSelecionado = 0;
        this.resposta = "Cancelamento de atendimento efetuado com sucesso!";
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao alterar o status do atendimento!";
      },
    });
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro") && this.excluir === false) {
      this.router.navigate([`/empresas/detalhes/${this.id_empresa}`],
        { queryParams: { aba: 3 } }
      )
    }
  }

  public voltar(): void {
    this.navigationHistoryService.navigateBack(
      `/empresas/detalhes/${this.id_empresa}?aba=3`,
      ['/empresas/detalhes', this.id_empresa]
    );
  }

  private moverModaisParaBody(ids: string[]): void {
    ids.forEach(id => {
      const modal = document.getElementById(id);
      const parent = modal?.parentNode;
      if (!modal || !parent || parent === document.body) {
        return;
      }

      this.movedModals.push({
        element: modal,
        parent,
        nextSibling: modal.nextSibling
      });
      document.body.appendChild(modal);
    });
  }

  private restaurarModais(): void {
    this.movedModals.forEach(({ element, parent, nextSibling }) => {
      if (nextSibling && parent.contains(nextSibling)) {
        parent.insertBefore(element, nextSibling);
        return;
      }

      parent.appendChild(element);
    });
  }

  public exportarPdf() {
    if (this.exportandoPdf) {
      return;
    }

    const elemento = document.getElementById('atendimento-detalhes-pdf');
    this.exportandoPdf = true;
    this.pdfExportService.exportElementToPdf(
      elemento,
      `Atendimento - ${this.atendimento?.id ?? 'Detalhes'}`
    ).catch((error) => {
      console.error('Erro ao exportar PDF do atendimento:', error);
      const message = error instanceof Error ? error.message : 'Nao foi possivel exportar o PDF.';
      this.toastService.error(message);
    }).finally(() => {
      this.exportandoPdf = false;
    });
  }

}

