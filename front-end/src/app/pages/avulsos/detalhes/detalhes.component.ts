import { MatDialog } from '@angular/material/dialog';
import { ConfirmarRetomadaComponent } from '../confirmar-retomada.component';
import { CodigoInternoPipe } from '@utils/codigo';
import { mensagemErroStatus } from '../erro-status';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../shared/ordenacao-tabela';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
﻿import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, OnDestroy, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormSubmitLoaderComponent } from '@components/form-submit-loader/form-submit-loader.component';
import { Venda } from '@models/venda';
import { Avulso } from '@models/avulso';
import { AvulsoService, BloqueioOs } from '@services/avulso.service';
import { ComercialService } from '@services/comercial.service';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { PdfExportService, ViaOs } from '@services/pdf-export.service';
import { ToastService } from '@services/toast.service';
import { getHttpErrorMessage } from '@utils/http-error.util';
import { StatusPipe } from 'app/pipes/status.pipe';


@Component({
  selector: 'app-detalhes',
  imports: [CodigoInternoPipe, RouterLink, CabecalhoOrdenavelComponent, FormsModule, MatFormFieldModule, MatSelectModule, CommonModule, StatusPipe, MatButtonModule, FormSubmitLoaderComponent],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent implements AfterViewInit, OnDestroy {
  readonly ordenacaoTabela1 = new OrdenacaoTabela();

  bloqueios: BloqueioOs[] = [];
  erroHistoricoBloqueios = false;

  ordenarTabela1(itens: NonNullable<typeof this.avulso>['pagamentos'] | undefined) {
    return this.ordenacaoTabela1.ordenar(itens, {
      forma_pagamento: item => this.formaPagamentoLabel(item.forma_pagamento),
      recebido: item => item.valor_pago + (item.troco ?? 0),
    });
  }

  readonly ordenacaoTabela2 = new OrdenacaoTabela();

  private readonly acompanhar = atualizacaoDaTela();
  private router = inject(Router);
  private avulsoService = inject(AvulsoService);
  private activatedRoute = inject(ActivatedRoute);
  private navigationHistoryService = inject(NavigationHistoryService);
  private pdfExportService = inject(PdfExportService);
  private comercialService = inject(ComercialService);
  private toastService = inject(ToastService);
  public perfil: string = sessionStorage.getItem('perfil') || '';
  public excluir: boolean = false;
  public resposta: string = '';
  private id: number = 0;
  public avulso: Avulso | undefined;
  public listaExecutores: Array<any> = [];
  private movedModals: Array<{ element: HTMLElement; parent: ParentNode; nextSibling: Node | null }> = [];

  public motivo_cancelamento = "";
  public exportandoPdf = false;

  public cancelamentoAberto = false;
  public motivoCancelamento = '';
  private dialog = inject(MatDialog);
  public alterandoStatus = false;
  public readonly statusDisponiveis = [5, 1, 2, 3, 6, 4];
  public mudarStatus(status: number): void {
    if (!this.avulso || this.alterandoStatus || status === this.avulso.status_atendimento) return;
    if (this.avulso.status_atendimento === 4 && (status === 3 || status === 6)) {
      if (status === 6 && this.perfil === 'USER') return;
      this.dialog.open(ConfirmarRetomadaComponent, {data: status, width: '440px'}).afterClosed().subscribe(ok => {
        if (ok === true && this.avulso?.status_atendimento === 4) this.gravarStatus(3, '', status === 6);
      });
      return;
    }
    if (status === 6) {
      if (this.perfil === 'USER' || this.avulso.status_atendimento !== 3) return;
      if (!this.avulso.id_chamado) {
        this.abrirVenda();
        return;
      }
      this.alterandoStatus = true;
      this.avulsoService.concluirChamadoSemCobranca(this.avulso.id).subscribe({
        next: concluida => {
          this.alterandoStatus = false;
          if (!concluida) return this.abrirVenda();
          this.toastService.success('OS concluída sem cobrança.');
          this.router.navigate(['/ordens-servico/quadro']);
        },
        error: erro => {
          this.alterandoStatus = false;
          this.toastService.error(mensagemErroStatus(erro));
        }
      });
      return;
    }
    if (status === 4) { this.motivoCancelamento = ''; this.cancelamentoAberto = true; return; }
    this.gravarStatus(status, '');
  }
  public gravarStatus(status: number, motivo: string, concluir = false): void {
    if (this.alterandoStatus || status === 6 || (status === 4 && !motivo.trim())) return;
    this.alterandoStatus = true;
    this.avulsoService.moverNoQuadro(Number(this.id), status, motivo).subscribe({
      next: () => {
        this.alterandoStatus = false;
        this.cancelamentoAberto = false;
        if (concluir && this.avulso) {
          this.avulso.status_atendimento = 3;
          this.mudarStatus(6);
          return;
        }
        this.carregarAtendimentoAvulso();
      },
      error: erro => { this.alterandoStatus = false; this.toastService.error(mensagemErroStatus(erro)); }
    });
  }


  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    if (this.id != null && this.id != undefined) {
      this.carregarAtendimentoAvulso();
    }
  }

  ngAfterViewInit(): void {
    this.acompanhar(['avulso', 'atendimento', 'vendas', 'orcamentos', 'portal', 'imagens'], () => this.carregarAtendimentoAvulso(), () => !this.alterandoStatus && !this.cancelamentoAberto && !this.excluir && !this.exportandoPdf);

    this.moverModaisParaBody(['modalConfirmacao']);
  }

  ngOnDestroy(): void {
    this.restaurarModais();
  }

  public vendaVinculada:Venda|null=null;
  public carregandoVenda=false;
  public erroVenda=false;
  public carregarAtendimentoAvulso() {
    this.avulsoService.buscarPorId(this.id).subscribe({
      next: (response) => {
        this.avulso = response;
        this.erroHistoricoBloqueios = false;
        this.avulsoService.historicoBloqueios(response.id).subscribe({
          next: bloqueios => this.bloqueios = bloqueios,
          error: () => this.erroHistoricoBloqueios = true
        });
        this.carregandoVenda=true;this.erroVenda=false;
        this.comercialService.buscarVendaPorOs(Number(this.id)).subscribe({next:venda=>{this.vendaVinculada=venda;this.carregandoVenda=false;},error:()=>{this.erroVenda=true;this.carregandoVenda=false;}});
        this.motivo_cancelamento = response.motivo_cancelamento;
        this.listaExecutores = JSON.parse(response.executores || '[]');
      },
      error: (error) => {
        console.log(error);
      }
    })
  }

  public abrirVenda(){this.router.navigate(['/comercial/pdv'],{queryParams:{origemTipo:'AVULSO',origemId:this.id}});}

  public alterarAvulso() {
    this.router.navigate([`/ordens-servico/cadastrar`],
      { queryParams: { id: this.id } }
    )
  }

  public abrirFluxoComercial() {
    this.comercialService.criarOrcamento({
      origem_tipo: 'AVULSO',
      origem_id: this.id
    }).subscribe({
      next: (response) => {
        this.router.navigate(['/comercial/orcamento'], {
          queryParams: { origemTipo: 'AVULSO', origemId: this.id, orcamentoId: response.id }
        });
      },
      error: (error) => {
        this.toastService.error(getHttpErrorMessage(error, 'Nao foi possivel abrir o orçamento.'));
      }
    });
  }

  public modalExcluirAvulso() {
    this.excluir = true;
    this.resposta = "Tem certeza que deseja excluir esse atendimento(Essa operaÃ§Ã£o Ã© irreversÃ­vel)?";
    document.getElementById("botaoModal")?.click();
  }

  public excluirAvulso() {
    this.excluir = false;
    this.avulsoService.excluirAvulso(this.id).subscribe({
      next: (response: any) => {
        this.resposta = "Atendimento avulso excluÃ­do com sucesso.";
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir o atendimento avulso!";
      },
    });
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro") && this.excluir === false) {
      this.router.navigate([`/ordens-servico/listar`]
      )
    }
  }

  public voltar(): void {
    this.navigationHistoryService.voltarDosDetalhesOs();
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

  public formaPagamentoLabel(forma: string | null | undefined): string {
    const labels: Record<string, string> = {
      PIX: 'PIX',
      BOLETO: 'Outros',
      CARTAO: 'Cartao credito',
      CARTAO_CREDITO: 'Cartao credito',
      CARTAO_DEBITO: 'Cartao debito',
      DINHEIRO: 'Dinheiro',
      MULTIPLO: 'Multiplo'
    };
    return labels[(forma || '').toUpperCase()] || forma || '-';
  }

  public get vendaFinalizada(): Venda | null {
    const venda = this.vendaVinculada;
    return !this.carregandoVenda && !this.erroVenda && venda && venda.id > 0 && venda.status === 'FINALIZADA'
      ? venda : null;
  }

  public get podeImprimirLaudo(): boolean {
    if (!this.avulso || this.carregandoVenda || this.erroVenda) return false;
    if (this.vendaFinalizada) return true;
    const os = this.avulso;
    const preparo = this.vendaVinculada;
    return [3, 6].includes(os.status_atendimento) && os.total === 0
      && (!preparo || (!preparo.id && preparo.total_geral === 0
        && ['RASCUNHO', 'FINALIZADA'].includes(preparo.status)));
  }

  public readonly avisoLaudo = 'Finalize a venda ou, para OS sem cobrança, finalize o atendimento.';

  public exportarPdf(via: ViaOs) {
    if (!this.avulso || this.exportandoPdf || (via !== 'entrada' && (this.carregandoVenda || this.erroVenda))) {
      return;
    }

    const venda = via === 'entrada' ? null : this.vendaFinalizada;
    if (via !== 'entrada' && !this.podeImprimirLaudo) {
      this.toastService.warning(this.avisoLaudo);
      return;
    }
    this.exportandoPdf = true;
    this.pdfExportService.exportarOrdem(this.avulso, via, venda, forma => this.formaPagamentoLabel(forma)).catch(erro => {
      this.toastService.error(erro instanceof Error ? erro.message : 'Não foi possível exportar o PDF.');
    }).finally(() => {
      this.exportandoPdf = false;
    });
  }

}

