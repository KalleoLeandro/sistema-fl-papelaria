import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, OnDestroy, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { FormGroup, FormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { FormSubmitLoaderComponent } from '@components/form-submit-loader/form-submit-loader.component';
import { Avulso } from '@models/avulso';
import { Empresa } from '@models/empresa';
import { Status } from '@models/status';
import { AvulsoService } from '@services/avulso.service';
import { ComercialService } from '@services/comercial.service';
import { LoginService } from '@services/login.service';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { PdfExportService } from '@services/pdf-export.service';
import { ToastService } from '@services/toast.service';
import { getHttpErrorMessage } from '@utils/http-error.util';
import { StatusPipe } from 'app/pipes/status.pipe';
import { QuillModule } from 'ngx-quill';

declare const bootstrap: any;

interface PagamentoEdicao {
  forma_pagamento: string;
  valor_informado: number;
}

@Component({
  selector: 'app-detalhes',
  imports: [CommonModule, FormsModule, QuillModule, StatusPipe, MatButtonModule, FormSubmitLoaderComponent],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent implements AfterViewInit, OnDestroy {
  private router = inject(Router);
  private avulsoService = inject(AvulsoService);
  private activatedRoute = inject(ActivatedRoute);
  private loginService = inject(LoginService);
  private navigationHistoryService = inject(NavigationHistoryService);
  private pdfExportService = inject(PdfExportService);
  private comercialService = inject(ComercialService);
  private toastService = inject(ToastService);
  private login: string = "";
  public perfil: string = sessionStorage.getItem('perfil') || '';
  public excluir: boolean = false;
  public resposta: string = '';
  private id: number = 0;
  public avulso: Avulso | undefined;
  public listaExecutores: Array<any> = [];
  private movedModals: Array<{ element: HTMLElement; parent: ParentNode; nextSibling: Node | null }> = [];

  statusSelecionado: number | null = null;
  public motivo_cancelamento: string = "";
  public formaPagamentoCobranca = 'PIX';
  public pagamentosEdicao: PagamentoEdicao[] = [];
  public readonly formasPagamentoDisponiveis = ['PIX', 'BOLETO', 'CARTAO_CREDITO', 'CARTAO_DEBITO', 'DINHEIRO'];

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
    if (this.id != null && this.id != undefined) {
      this.carregarAtendimentoAvulso();
    }
  }

  ngAfterViewInit(): void {
    this.moverModaisParaBody(['modalConfirmacao', 'modalMotivoCancelamento', 'modalCobrancaFinalizacao']);
  }

  ngOnDestroy(): void {
    this.restaurarModais();
  }

  public carregarAtendimentoAvulso() {
    this.avulsoService.buscarPorId(this.id).subscribe({
      next: (response) => {
        this.avulso = response; 
        this.motivo_cancelamento = response.motivo_cancelamento;       
        this.listaExecutores = JSON.parse(response.executores);
      },
      error: (error) => {
        console.log(error);
      }
    })
  }

  public alterarAvulso() {
    this.router.navigate([`/avulsos/cadastrar`],
      { queryParams: { id: this.id } }
    )
  }

  public abrirFluxoComercial() {
    this.comercialService.criarOrcamento({
      origem_tipo: 'AVULSO',
      origem_id: this.id
    }).subscribe({
      next: (response) => {
        if (response.status === 'REJEITADO') {
          const confirmou = window.confirm('Ja existe uma ordem rejeitada para este atendimento avulso. Deseja reabrir essa ordem?');
          if (!confirmou) {
            return;
          }

          this.comercialService.reabrirOrcamento({ id_orcamento: response.id }).subscribe({
            next: (orcamentoReaberto) => {
              this.router.navigate(['/comercial/orcamento'], {
                queryParams: { origemTipo: 'AVULSO', origemId: this.id, orcamentoId: orcamentoReaberto.id }
              });
            },
            error: (error) => {
              this.toastService.error(getHttpErrorMessage(error, 'Nao foi possivel reabrir o orçamento.'));
            }
          });
          return;
        }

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

  public alterarStatusAvulso() {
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
      } else if (this.statusSelecionado === 3 && this.totalAvulso > 0) {
        this.prepararCobrancaFinalizacao();
        this.abrirModalCobrancaFinalizacao();
      } else {
        this.motivo_cancelamento = "";
        this.salvarStatusAvulso();
      }
    }
  }

  public get pagamentoMultiploAtivo(): boolean {
    return this.formaPagamentoCobranca === 'MULTIPLO';
  }

  public get totalAvulso(): number {
    return Number(this.avulso?.total || 0);
  }

  public get totalPagoInformado(): number {
    if (!this.pagamentoMultiploAtivo) {
      return this.totalAvulso;
    }

    return this.pagamentosEdicao.reduce((total, pagamento) => total + Number(pagamento.valor_informado || 0), 0);
  }

  public get trocoPagamento(): number {
    return Number(Math.max(this.totalPagoInformado - this.totalAvulso, 0).toFixed(2));
  }

  public get saldoPagamento(): number {
    return Number(Math.max(this.totalAvulso - this.totalPagoInformado, 0).toFixed(2));
  }

  public aoAlterarFormaPagamentoCobranca(): void {
    if (!this.pagamentoMultiploAtivo) {
      this.pagamentosEdicao = [];
      return;
    }

    if (!this.pagamentosEdicao.length) {
      this.pagamentosEdicao = [this.novoPagamentoEdicao()];
    }
  }

  public adicionarPagamentoEdicao(): void {
    this.pagamentosEdicao = [...this.pagamentosEdicao, this.novoPagamentoEdicao()];
  }

  public removerPagamentoEdicao(index: number): void {
    this.pagamentosEdicao = this.pagamentosEdicao.filter((_, currentIndex) => currentIndex !== index);
    if (!this.pagamentosEdicao.length) {
      this.pagamentosEdicao = [this.novoPagamentoEdicao()];
    }
  }

  public confirmarCobrancaFinalizacao(): void {
    if (!this.avulso) {
      return;
    }

    if (!this.validarCobrancaFinalizacao()) {
      return;
    }

    this.avulsoService.atualizarAvulsoPayload(this.montarPayloadAtualizacaoComCobranca()).subscribe({
      next: () => {
        this.fecharModalCobrancaFinalizacao();
        this.motivo_cancelamento = "";
        this.salvarStatusAvulso();
      },
      error: (error) => {
        this.toastService.error(getHttpErrorMessage(error, 'Nao foi possivel registrar a cobranca da ordem de servico.'));
      }
    });
  }

  public salvarStatusAvulso() {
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
    this.avulsoService.alterarStatusAtendimento(this.id, Number(this.statusSelecionado), this.motivo_cancelamento).subscribe({
      next: (response: any) => {
        this.carregarAtendimentoAvulso();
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
      this.router.navigate([`/avulsos/listar`]
      )
    }
  }

  public voltar(): void {
    this.navigationHistoryService.navigateBack('/avulsos/listar');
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

  private prepararCobrancaFinalizacao(): void {
    const pagamentosExistentes = this.avulso?.pagamentos || [];
    this.formaPagamentoCobranca = this.normalizarFormaPagamento(this.avulso?.forma_pagamento || 'PIX');
    this.pagamentosEdicao = pagamentosExistentes.map((pagamento) => ({
      forma_pagamento: this.normalizarFormaPagamento(pagamento.forma_pagamento || 'PIX'),
      valor_informado: Number(pagamento.valor_pago || 0)
    }));

    if (this.pagamentoMultiploAtivo && !this.pagamentosEdicao.length) {
      this.pagamentosEdicao = [this.novoPagamentoEdicao()];
    }
  }

  private abrirModalCobrancaFinalizacao(): void {
    const modalElement = document.getElementById('modalCobrancaFinalizacao');
    if (!modalElement) {
      return;
    }

    bootstrap.Modal.getOrCreateInstance(modalElement).show();
  }

  private fecharModalCobrancaFinalizacao(): void {
    const modalElement = document.getElementById('modalCobrancaFinalizacao');
    if (!modalElement) {
      return;
    }

    bootstrap.Modal.getOrCreateInstance(modalElement).hide();
  }

  private novoPagamentoEdicao(): PagamentoEdicao {
    return {
      forma_pagamento: 'PIX',
      valor_informado: 0
    };
  }

  public formaPagamentoLabel(forma: string | null | undefined): string {
    const labels: Record<string, string> = {
      PIX: 'PIX',
      BOLETO: 'Boleto',
      CARTAO: 'Cartao credito',
      CARTAO_CREDITO: 'Cartao credito',
      CARTAO_DEBITO: 'Cartao debito',
      DINHEIRO: 'Dinheiro',
      MULTIPLO: 'Multiplo'
    };
    return labels[(forma || '').toUpperCase()] || forma || '-';
  }

  private normalizarFormaPagamento(forma: string | null | undefined): string {
    return (forma || '').toUpperCase() === 'CARTAO' ? 'CARTAO_CREDITO' : (forma || '');
  }

  private validarCobrancaFinalizacao(): boolean {
    if (!this.formaPagamentoCobranca) {
      this.toastService.warning('Selecione a forma de pagamento para finalizar a ordem de servico.');
      return false;
    }

    if (!this.pagamentoMultiploAtivo) {
      return true;
    }

    if (!this.pagamentosEdicao.some((pagamento) => Number(pagamento.valor_informado || 0) > 0)) {
      this.toastService.warning('Informe ao menos um pagamento para finalizar a ordem de servico.');
      return false;
    }

    if (this.saldoPagamento > 0) {
      this.toastService.warning('Os pagamentos informados ainda nao cobrem o total da ordem de servico.');
      return false;
    }

    return true;
  }

  private montarPayloadAtualizacaoComCobranca(): any {
    return {
      id: this.avulso?.id,
      nome_cliente: this.avulso?.nome_cliente,
      tipo_pessoa: this.avulso?.tipo_pessoa,
      cpf_cnpj: this.avulso?.cpf_cnpj,
      ie: this.avulso?.ie,
      razao_social: this.avulso?.razao_social,
      contato: this.avulso?.contato,
      tipo_atendimento: this.avulso?.tipo_atendimento,
      data_inicio: this.formatarDataHoraPayload(this.avulso?.data_inicio),
      data_fim: this.formatarDataHoraPayload(this.avulso?.data_fim),
      executores: this.avulso?.executores,
      descricao: this.avulso?.descricao,
      cep: this.avulso?.cep,
      endereco: this.avulso?.endereco,
      numero: this.avulso?.numero,
      complemento: this.avulso?.complemento,
      bairro: this.avulso?.bairro,
      cidade: this.avulso?.cidade,
      uf: this.avulso?.uf,
      telefone: this.avulso?.telefone,
      celular: this.avulso?.celular,
      email: this.avulso?.email,
      forma_pagamento: this.formaPagamentoCobranca,
      deslocamento: this.avulso?.deslocamento,
      valor_deslocamento: this.avulso?.valor_deslocamento,
      total: this.avulso?.total,
      observacoes: '',
      justificativa_alteracao_data: '',
      pagamentos: this.pagamentoMultiploAtivo
        ? this.pagamentosEdicao
            .filter((pagamento) => pagamento.forma_pagamento && Number(pagamento.valor_informado || 0) > 0)
            .map((pagamento) => ({
              forma_pagamento: pagamento.forma_pagamento,
              valor_pago: Number(pagamento.valor_informado || 0)
            }))
        : []
    };
  }

  private formatarDataHoraPayload(value: string | Date | null | undefined): string {
    if (!value) {
      return '';
    }

    const date = value instanceof Date ? value : new Date(value);
    if (Number.isNaN(date.getTime())) {
      return '';
    }

    const dia = `${date.getDate()}`.padStart(2, '0');
    const mes = `${date.getMonth() + 1}`.padStart(2, '0');
    const ano = date.getFullYear();
    const hora = `${date.getHours()}`.padStart(2, '0');
    const minuto = `${date.getMinutes()}`.padStart(2, '0');
    return `${dia}/${mes}/${ano} ${hora}:${minuto}`;
  }

  public exportarPdf() {
    if (this.exportandoPdf) {
      return;
    }

    const elemento = document.getElementById('avulso-detalhes-pdf');
    this.exportandoPdf = true;
    this.pdfExportService.exportElementToPdf(
      elemento,
      `Ordem de ServiÃ§o - ${this.avulso?.id ?? 'Detalhes'}`
    ).catch(() => {
      this.toastService.error('Nao foi possivel exportar o PDF.');
    }).finally(() => {
      this.exportandoPdf = false;
    });
  }

}

