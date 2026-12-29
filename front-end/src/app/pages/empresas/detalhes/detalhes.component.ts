import { CodigoInternoPipe } from '@utils/codigo';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../shared/ordenacao-tabela';
import { atualizacaoDaTela } from '@services/atualizacoes.service';
import { CommonModule } from '@angular/common';
import { Component, OnDestroy, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { FormsModule } from '@angular/forms';
import { Router, ActivatedRoute, RouterLink, RouterLinkActive } from '@angular/router';
import { FormSubmitLoaderComponent } from '@components/form-submit-loader/form-submit-loader.component';
import { Empresa } from '@models/empresa';
import { ListaAtendimentoResponse } from '@models/listaAtendimentoResponse';
import { ListaEquipamementoResponse } from '@models/listaEquipamentoResponse';
import { AtendimentoService } from '@services/atendimento.service';
import { EmpresasService } from '@services/empresas.service';
import { EquipamentoService } from '@services/equipamento.service';
import { LoginService } from '@services/login.service';
import { PdfExportService } from '@services/pdf-export.service';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { ToastService } from '@services/toast.service';
import { getHttpErrorMessage } from 'app/utils/http-error.util';
import { StatusPipe } from 'app/pipes/status.pipe';
import * as bootstrap from 'bootstrap';
import { QuillModule } from 'ngx-quill';

@Component({
  selector: 'app-detalhes',
  imports: [CodigoInternoPipe, CabecalhoOrdenavelComponent, CommonModule, FormsModule, RouterLink, QuillModule, StatusPipe, MatButtonModule, MatDatepickerModule, MatFormFieldModule, MatInputModule, FormSubmitLoaderComponent],
  templateUrl: './detalhes.component.html',
  styleUrl: './detalhes.component.css'
})
export class DetalhesComponent implements OnDestroy {
  readonly ordenacaoTabela1 = new OrdenacaoTabela(() => { this.page = 1; this.carregarEquipamentos(); });
  readonly ordenacaoTabela2 = new OrdenacaoTabela(() => { this.pageHistorico = 1; this.carregarHistoricoAtendimentos(); });

  ordenarTabela2(itens: ReturnType<typeof this.listaAtendimentos>['lista']) {
    return this.ordenacaoTabela2.ordenar(itens, {
      executores: item => this.formatarExecutores(item.executores),
    });
  }


  private readonly acompanhar = atualizacaoDaTela();

  private router = inject(Router);
  private equipamentoService = inject(EquipamentoService);
  private activatedRoute = inject(ActivatedRoute);
  private empresaService = inject(EmpresasService);
  private atendimentoService = inject(AtendimentoService);
  private loginService = inject(LoginService);
  private pdfExportService = inject(PdfExportService);
  private navigationHistoryService = inject(NavigationHistoryService);
  private toastService = inject(ToastService);
  public perfil: string = "";
  public excluir: boolean = false;
  public resposta: string = "";
  public empresa: Empresa | undefined;
  public pessoaFisica = false;
  public dadosInfra: string | undefined;
  public page: number = 1;
  public pageHistorico: number = 1;
  public listaEquipamentos = signal<ListaEquipamementoResponse>({ lista: [], total: 0 });
  public listaAtendimentos = signal<ListaAtendimentoResponse>({ lista: [], total: 0 });
  public listaHistorico = signal<any>({ lista: [], total: 0 });
  public paginacao = [{
    numero: 10, descricao: '10 por página'
  },
  {
    numero: 25, descricao: '25 por página'
  },
  {
    numero: 50, descricao: '50 por página'
  }];
  public paginacaoHistorico = [{
    numero: 10, descricao: '10 por página'
  },
  {
    numero: 25, descricao: '25 por página'
  },
  {
    numero: 50, descricao: '50 por página'
  }];
  public limit = 10;
  public limitHistorico = 10;
  public totalPages: number = 0;
  public totalPagesHistorico: number = 0;
  public exportandoPdf = false;
  public salvandoInfra = false;
  public dataInicialRelatorio: Date | null = null;
  public dataFinalRelatorio: Date | null = null;

  public idExcluir: number = 0;
  private id: number = 0;

  private tipoExclusao: number = 0;
  private modalRelatorioParent: Node | null = null;
  private modalRelatorioNextSibling: Node | null = null;

  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    this.pessoaFisica = this.activatedRoute.snapshot.data['tipoPessoa'] === 'f';
    if (this.id != null && this.id != undefined) {
      if (this.pessoaFisica) {
        this.carregarCliente();
      } else {
        this.carregarEmpresa();
        this.carregarEquipamentos();
        this.carregarHistoricoAtendimentos();
      }
    }
  }

  public quillConfig = {
    toolbar: {
      container: [
        ['bold', 'italic', 'underline'],
        [{ 'size': ['small', false, 'large', 'huge'] }],
        [{ 'list': 'ordered' }, { 'list': 'bullet' }],
        [{ 'align': [] }],
        ['clean']
      ],
      handlers: {
        save: () => this.salvarDadosInfra()
      }
    }
  };


  ngOnInit() {
    this.acompanhar(['avulso', 'atendimento', 'vendas', 'portal'], () => this.carregarHistoricoAtendimentos(), () => !!this.id);
    this.acompanhar(['equipamento', 'manutencao'], () => this.carregarEquipamentos(), () => !!this.id);

    this.loginService.getPerfil().subscribe({
      next: (response) => {
        this.perfil = response.role;
      },
      error: (error) => {
        console.log(error);
      }
    })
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

  public carregarEmpresa() {
    this.empresaService.buscarPorId(this.id).subscribe({
      next: (response) => {
        this.dadosInfra = response.infraestrutura;
        this.empresa = response;
      },
      error: (error) => {
        console.log(error);
      }
    })
  }

  public carregarCliente() {
    this.empresaService.buscarClientePorId(this.id).subscribe({
      next: cliente => {
        this.empresa = {
          id: cliente.id,
          tipo_pessoa: 'f',
          nome_fantasia: cliente.nome,
          razao_social: '',
          cnpj: cliente.documento,
          cep: cliente.cep,
          endereco: cliente.endereco,
          numero: cliente.numero,
          complemento: cliente.complemento,
          bairro: cliente.bairro,
          cidade: cliente.cidade,
          uf: cliente.uf,
          telefone: cliente.telefone,
          celular: cliente.celular,
          email: cliente.email,
          contato: cliente.contato
        } as Empresa;
      },
      error: error => this.toastService.error(getHttpErrorMessage(error, 'Erro ao carregar o cliente.'))
    });
  }

  public carregarEquipamentos() {
    this.equipamentoService.buscarEquipamentosPorPagina(this.page, this.limit, this.id, ...this.ordenacaoTabela1.parametros).subscribe({
      next: (response: ListaEquipamementoResponse) => {
        this.listaEquipamentos.set(response);
        this.totalPages = Math.ceil(response.total / this.limit);
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public carregarHistoricoAtendimentos() {
    this.atendimentoService.buscarAtendimentosPorPagina(this.pageHistorico, this.limitHistorico, this.id, ...this.ordenacaoTabela2.parametros).subscribe({
      next: (response: ListaAtendimentoResponse) => {
        this.listaAtendimentos.set(response);
        this.totalPagesHistorico = Math.ceil(response.total / this.limitHistorico);
      },
      error: (error: any) => {
        console.log(error);
      },
    })
  }

  public salvarDadosInfra() {
    if (this.dadosInfra && !this.salvandoInfra) {
      this.salvandoInfra = true;
      this.empresaService.salvarDadosInfra(this.dadosInfra, this.id).subscribe({
        next: (response) => {
          this.toastService.success('Dados de infraestrutura salvos com sucesso.');
          this.resposta = "Dados salvos com sucesso!";
          document.getElementById("botaoModal")?.click();
          this.salvandoInfra = false;
        },
        error: (error) => {
          console.log(error);
          this.toastService.error(getHttpErrorMessage(error, 'Nao foi possivel salvar os dados de infraestrutura.'));
          this.salvandoInfra = false;
        }
      });
    }
  }

  public alterarEmpresa() {
    this.router.navigate([`/clientes/cadastrar/${this.id}`],
      this.pessoaFisica ? { queryParams: { tipo: 'f' } } : undefined);
  }

  public modalExcluirEmpresa() {
    if (!window.confirm('Tem certeza que deseja excluir essa empresa? Essa operação é irreversível.')) {
      return;
    }

    this.excluir = false;
    this.idExcluir = this.id;
    this.excluirEmpresa();
  }

  public excluirEmpresa() {
    this.empresaService.excluirEmpresa(this.idExcluir).subscribe({
      next: () => {
        this.toastService.success('Empresa excluída com sucesso.');
        this.router.navigate(['/clientes/listar']);
      },
      error: (error: any) => {
        this.toastService.error(getHttpErrorMessage(error, 'Erro ao excluir a empresa!'));
      },
    });
  }
  public alterarEquipamento(id: number) {
    this.router.navigate(
      ['/equipamentos/cadastrar'],
      { queryParams: { id_empresa: this.id, id: id } }
    );
  }

  public cadastrarNovoEquipamento() {
    this.router.navigate(
      ['/equipamentos/cadastrar'],
      { queryParams: { id_empresa: this.id } }
    );
  }

  public cadastrarNovoAtendimento() {
    this.router.navigate(
      ['/chamados/cadastrar'],
      { queryParams: { id_empresa: this.id } }
    );
  }

  public irParaPagina(pagina: number): void {
    if (pagina >= 1 && pagina <= this.totalPages) {
      this.page = pagina;
      this.carregarEquipamentos();
    }
  }

  public paginaAnterior(): void {
    if (this.page > 1) {
      this.page--;
      this.carregarEquipamentos();
    }
  }

  public proximaPagina(): void {
    if (this.page < this.totalPages) {
      this.page++;
      this.carregarEquipamentos();
    }
  }

  public mudarTamanho() {
    this.page = 1;
    this.carregarEquipamentos();
  }

  public modalExcluirEquipamento(id: number) {
    this.excluir = true;
    this.idExcluir = id;
    this.tipoExclusao = 1;
    this.resposta = "Tem certeza que deseja excluir essa equipamento(Essa operação é irreversível)?";
    document.getElementById("botaoModal")?.click();
  }

  public excluirPorTipo() {
    switch (this.tipoExclusao) {
      case 1:
        this.excluirEquipamento();
        break;
      case 2:
        break;
      case 3:
        this.excluirHistoricoAtendimento();
        break;
    }
  }

  public excluirEquipamento() {
    this.excluir = false;
    this.equipamentoService.excluirEquipamento(this.idExcluir).subscribe({
      next: (response: any) => {
        this.resposta = "Equipamento excluído com sucesso.";
        this.carregarEquipamentos();
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir o equipamento!";
      },
    });
  }

  public excluirHistoricoAtendimento() {
    this.excluir = false;
    this.atendimentoService.excluirHistoricoAtendimento(this.idExcluir).subscribe({
      next: (response: any) => {
        this.resposta = "Atendimento excluído com sucesso.";
        this.carregarHistoricoAtendimentos();
      },
      error: (error: any) => {
        console.log(error);
        this.resposta = "Erro ao excluir o atendimento!";
      },
    });
  }

  public detalharAtendimento(id: number) {
    this.router.navigate([`/chamados/detalhes/${id}`],
      { queryParams: { id_empresa: this.id } }
    );
  }

  public mudarTamanhoHistorico() {
    this.pageHistorico = 1;
    this.carregarHistoricoAtendimentos();
  }

  public irParaPaginaHistorico(pagina: number): void {
    if (pagina >= 1 && pagina <= this.totalPagesHistorico) {
      this.pageHistorico = pagina;
      this.carregarHistoricoAtendimentos();
    }
  }

  public paginaAnteriorHistorico(): void {
    if (this.pageHistorico > 1) {
      this.pageHistorico--;
      this.carregarHistoricoAtendimentos();
    }
  }

  public proximaPaginaHistorico(): void {
    if (this.pageHistorico < this.totalPagesHistorico) {
      this.pageHistorico++;
      this.carregarHistoricoAtendimentos();
    }
  }

  public modalExcluirHistoricoAtendimento(id: number) {
    this.excluir = true;
    this.tipoExclusao = 3;
    this.idExcluir = id;
    this.resposta = "Tem certeza que deseja excluir essa atendimento(Essa operação é irreversível)?";
    document.getElementById("botaoModal")?.click();
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro") && this.excluir === false) {
      this.router.navigate(['/clientes/listar'])
    }
  }

  public voltar() {
    this.navigationHistoryService.navigateBack('/clientes/listar');
  }

  public exportarPdf() {
    if (this.exportandoPdf) {
      return;
    }

    const elemento = document.getElementById('empresa-detalhes-pdf');
    this.exportandoPdf = true;
    this.pdfExportService.exportElementToPdf(
      elemento,
      `${this.pessoaFisica ? 'Cliente' : 'Empresa'} - ${this.empresa?.nome_fantasia ?? 'Detalhes'}`
    ).catch((error) => {
      console.error('Erro ao exportar PDF da empresa:', error);
      const message = error instanceof Error ? error.message : 'Nao foi possivel exportar o PDF.';
      this.toastService.error(message);
    }).finally(() => {
      this.exportandoPdf = false;
    });
  }

  public abrirModalRelatorioPeriodo(): void {
    const modalElement = document.getElementById('modalRelatorioPeriodo');
    if (modalElement) {
      // O MatSidenav cria um contexto de empilhamento próprio. Levar o modal ao
      // body evita que o backdrop global do Bootstrap fique acima dele.
      if (modalElement.parentNode !== document.body) {
        this.modalRelatorioParent = modalElement.parentNode;
        this.modalRelatorioNextSibling = modalElement.nextSibling;
        document.body.appendChild(modalElement);
      }
      bootstrap.Modal.getOrCreateInstance(modalElement).show();
    }
  }

  public get periodoRelatorioInvalido(): boolean {
    return !this.dataInicialRelatorio || !this.dataFinalRelatorio
      || this.dataFinalRelatorio.getTime() < this.dataInicialRelatorio.getTime();
  }

  public aplicarMascaraData(event: Event): void {
    const input = event.target as HTMLInputElement;
    const digits = input.value.replace(/\D/g, '').slice(0, 8);
    const maskedValue = digits.length <= 2
      ? digits
      : digits.length <= 4
        ? `${digits.slice(0, 2)}/${digits.slice(2)}`
        : `${digits.slice(0, 2)}/${digits.slice(2, 4)}/${digits.slice(4)}`;
    if (input.value !== maskedValue) {
      input.value = maskedValue;
      queueMicrotask(() => input.dispatchEvent(new Event('input', { bubbles: true })));
    }
  }

  public ngOnDestroy(): void {
    const modalElement = document.getElementById('modalRelatorioPeriodo');
    if (modalElement) {
      bootstrap.Modal.getInstance(modalElement)?.dispose();
      this.restaurarModalRelatorio(modalElement);
    }
    document.querySelectorAll('.modal-backdrop').forEach(backdrop => backdrop.remove());
    document.body.classList.remove('modal-open');
    document.body.style.removeProperty('padding-right');
  }

  private restaurarModalRelatorio(modalElement: HTMLElement): void {
    if (!this.modalRelatorioParent || modalElement.parentNode !== document.body) {
      return;
    }
    if (this.modalRelatorioNextSibling?.parentNode === this.modalRelatorioParent) {
      this.modalRelatorioParent.insertBefore(modalElement, this.modalRelatorioNextSibling);
    } else {
      this.modalRelatorioParent.appendChild(modalElement);
    }
  }

  public exportarPdfPeriodo(): void {
    if (!this.empresa || this.exportandoPdf) {
      return;
    }
    if (!this.dataInicialRelatorio || !this.dataFinalRelatorio) {
      this.toastService.error('Informe a data inicial e a data final.');
      return;
    }
    if (this.dataFinalRelatorio.getTime() < this.dataInicialRelatorio.getTime()) {
      this.toastService.error('A data final deve ser igual ou posterior à data inicial.');
      return;
    }

    const dataInicial = this.formatarDataRelatorio(this.dataInicialRelatorio);
    const dataFinal = this.formatarDataRelatorio(this.dataFinalRelatorio);

    let aba: Window;
    try {
      aba = this.pdfExportService.abrirAbaPdf();
    } catch (erro) {
      this.toastService.error(erro instanceof Error ? erro.message : 'Não foi possível abrir o PDF.');
      return;
    }

    const modalElement = document.getElementById('modalRelatorioPeriodo');
    if (modalElement) {
      bootstrap.Modal.getOrCreateInstance(modalElement).hide();
    }
    this.exportandoPdf = true;
    this.empresaService.buscarRelatorioPeriodoClientes(this.id, this.pessoaFisica ? 'f' : 'j', dataInicial, dataFinal).subscribe({
      next: relatorio => {
        if (aba.closed) { this.exportandoPdf = false; return; }
        this.pdfExportService.exportCompanyPeriodReport(
          this.empresa!, dataInicial, dataFinal, relatorio, aba
        ).catch(error => {
          aba.close();
          console.error('Erro ao exportar relatório do período:', error);
          this.toastService.error('Não foi possível gerar o PDF do período.');
        }).finally(() => this.exportandoPdf = false);
      },
      error: error => {
        aba.close();
        this.toastService.error(getHttpErrorMessage(error, 'Não foi possível carregar os dados do período.'));
        this.exportandoPdf = false;
      }
    });
  }

  private formatarDataRelatorio(data: Date): string {
    const ano = data.getFullYear();
    const mes = String(data.getMonth() + 1).padStart(2, '0');
    const dia = String(data.getDate()).padStart(2, '0');
    return `${ano}-${mes}-${dia}`;
  }

  formatarExecutores(json: string): string {
    try {
      const executores = JSON.parse(json);
      return executores.map((e: any) => e.nome).join(', ');
    } catch {
      return '';
    }
  }
}

