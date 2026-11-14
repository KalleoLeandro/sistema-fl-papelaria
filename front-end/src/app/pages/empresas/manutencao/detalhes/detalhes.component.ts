import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, OnDestroy, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { ActivatedRoute, Router } from '@angular/router';
import { FormSubmitLoaderComponent } from '@components/form-submit-loader/form-submit-loader.component';
import { QuillModule } from 'ngx-quill';

import { Manutencao } from '@models/manutencao';
import { Status } from '@models/status';
import { ComercialService } from '@services/comercial.service';
import { LoginService } from '@services/login.service';
import { ManutencaoService } from '@services/manutencao.service';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { PdfExportService } from '@services/pdf-export.service';
import { ToastService } from '@services/toast.service';
import { StatusPipe } from 'app/pipes/status.pipe';
import { getHttpErrorMessage } from '@utils/http-error.util';

@Component({
  selector: 'app-detalhes',
  imports: [CommonModule, FormsModule, StatusPipe, QuillModule, MatButtonModule, FormSubmitLoaderComponent],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent implements AfterViewInit, OnDestroy {
  private router = inject(Router);
  private manutencaoService = inject(ManutencaoService);
  private activatedRoute = inject(ActivatedRoute);
  private loginService = inject(LoginService);
  private pdfExportService = inject(PdfExportService);
  private comercialService = inject(ComercialService);
  private navigationHistoryService = inject(NavigationHistoryService);
  private toastService = inject(ToastService);

  public manutencao: Manutencao | undefined;
  private id: number;
  public perfil: string = sessionStorage.getItem('perfil') || '';
  public resposta = '';
  public excluir = true;
  private id_equipamento = 0;
  private id_empresa = 0;
  public listaExecutores: Array<any> = [];
  private login = '';
  private movedModals: Array<{ element: HTMLElement; parent: ParentNode; nextSibling: Node | null }> = [];

  public status_atendimento: Array<Status> = [
    { id: 1, descricao: 'AGUARDANDO ATENDIMENTO' },
    { id: 5, descricao: 'AGENDADO' },
    { id: 2, descricao: 'EM ATENDIMENTO' },
    { id: 6, descricao: 'CONCLUÍDO' },
    { id: 3, descricao: 'FINALIZADO' },
    { id: 4, descricao: 'CANCELADO' }
  ];

  statusSelecionado: number | null = null;
  public motivo_cancelamento = '';
  public mostrarSelecao = false;
  public exportandoPdf = false;

  public quillConfig = {
    toolbar: {
      container: [
        ['bold', 'italic', 'underline'],
        [{ size: ['small', false, 'large', 'huge'] }],
        [{ list: 'ordered' }, { list: 'bullet' }],
        [{ align: [] }],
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

  ngAfterViewInit(): void {
    this.moverModaisParaBody(['modalConfirmacaoEmpresa', 'modalMotivoCancelamento']);
  }

  ngOnDestroy(): void {
    this.restaurarModais();
  }

  public carregarManutencaoPorId(id: number) {
    this.manutencaoService.buscarPorId(id).subscribe({
      next: (response: Manutencao) => {
        this.manutencao = response;
        this.listaExecutores = JSON.parse(response.executores);
      },
      error: (error: any) => {
        console.log(error);
      }
    });
  }

  public alterarManutencao() {
    this.router.navigate(
      ['/manutencao/cadastrar'],
      { queryParams: { id_equipamento: this.id_equipamento, id_manutencao: this.id } }
    );
  }

  public abrirFluxoComercial() {
    this.comercialService.criarOrcamento({
      origem_tipo: 'MANUTENCAO',
      origem_id: this.id
    }).subscribe({
      next: (response) => {
        if (response.status === 'REJEITADO') {
          const confirmou = window.confirm('Ja existe uma ordem rejeitada para esta manutencao. Deseja reabrir essa ordem?');
          if (!confirmou) {
            return;
          }

          this.comercialService.reabrirOrcamento({ id_orcamento: response.id }).subscribe({
            next: (orcamentoReaberto) => {
              this.router.navigate(['/comercial/orcamento'], {
                queryParams: { origemTipo: 'MANUTENCAO', origemId: this.id, orcamentoId: orcamentoReaberto.id }
              });
            },
            error: (error) => {
              this.toastService.error(getHttpErrorMessage(error, 'Nao foi possivel reabrir o orçamento.'));
            }
          });
          return;
        }

        this.router.navigate(['/comercial/orcamento'], {
          queryParams: { origemTipo: 'MANUTENCAO', origemId: this.id, orcamentoId: response.id }
        });
      },
      error: (error) => {
      this.toastService.error(getHttpErrorMessage(error, 'Nao foi possivel abrir o orçamento.'));
      }
    });
  }

  public alterarStatusManutencao() {
    this.mostrarSelecao = false;

    if (this.statusSelecionado !== null) {
      if (this.statusSelecionado === 4) {
        this.loginService.buscarPorToken().subscribe({
          next: (response: any) => {
            this.login = response.nome;
          },
          error: (error: any) => {
            console.log(error);
            this.resposta = 'Erro ao localizar o executor!';
          }
        });
        document.getElementById('botaoModalMotivoCancelamento')?.click();
      } else {
        this.motivo_cancelamento = '';
        this.salvarStatusManutencao();
      }
    }
  }

  public salvarStatusManutencao() {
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

    this.manutencaoService.alterarStatusManutencao(this.id, Number(this.statusSelecionado), this.motivo_cancelamento).subscribe({
      next: () => {
        this.carregarManutencaoPorId(this.id);
        this.statusSelecionado = 0;
        this.resposta = 'Cancelamento de atendimento efetuado com sucesso!';
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = 'Erro ao alterar o status do atendimento!';
      }
    });
  }

  public modalExcluirManutencao() {
    const confirmou = window.confirm('Tem certeza que deseja excluir esta manutenÃ§Ã£o? Essa operaÃ§Ã£o Ã© irreversÃ­vel.');
    if (!confirmou) {
      return;
    }

    this.excluirManutencao();
  }

  public excluirManutencao() {
    this.manutencaoService.excluirManutencao(this.id).subscribe({
      next: () => {
        this.toastService.success('ManutenÃ§Ã£o excluÃ­da com sucesso.');
        this.router.navigate(
          [`/equipamentos/detalhes/${this.id_equipamento}`],
          { queryParams: { id_empresa: this.id_empresa, aba: 2 } }
        );
      },
      error: (error: any) => {
        console.log(error);
        this.toastService.error(getHttpErrorMessage(error, 'Erro ao excluir a manutenÃ§Ã£o!'));
      }
    });
  }

  public redirecionar() {}

  public voltar(): void {
    this.navigationHistoryService.navigateBack(
      `/equipamentos/detalhes/${this.id_equipamento}`,
      ['/equipamentos/detalhes', this.id_equipamento]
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

    const elemento = document.getElementById('manutencao-detalhes-pdf');
    this.exportandoPdf = true;
    this.pdfExportService.exportElementToPdf(
      elemento,
      `ManutenÃ§Ã£o - ${this.manutencao?.id ?? 'Detalhes'}`
    ).catch((error) => {
      console.error('Erro ao exportar PDF da manutencao:', error);
      const message = error instanceof Error ? error.message : 'Nao foi possivel exportar o PDF.';
      this.toastService.error(message);
    }).finally(() => {
      this.exportandoPdf = false;
    });
  }
}

