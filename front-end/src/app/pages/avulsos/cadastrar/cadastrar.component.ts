import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, OnDestroy, OnInit, ViewChild, inject, signal } from '@angular/core';
import { Cliente } from '@models/cliente';
import { AbstractControl, FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatAutocompleteModule, MatAutocompleteSelectedEvent, MatAutocompleteTrigger } from '@angular/material/autocomplete';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatRadioModule } from '@angular/material/radio';
import { MatSelectModule } from '@angular/material/select';
import { MatTimepickerModule } from '@angular/material/timepicker';
import { ActivatedRoute, Router } from '@angular/router';
import { ImagemManagerComponent } from '@components/imagem-manager/imagem-manager.component';
import { AvulsoService } from '@services/avulso.service';
import { ComercialService } from '@services/comercial.service';
import { LoginService } from '@services/login.service';
import { ToastService } from '@services/toast.service';
import { UtilsService } from '@services/utils.service';
import { getHttpErrorMessage } from 'app/utils/http-error.util';
import { formatDateToTimeText, formatTimeOnBlur, formatTimeOnTyping } from 'app/utils/time-input.util';
import { cpfCnpjValidator } from '@utils/cpf-cnpj-validator.util';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { NgxMaskDirective } from 'ngx-mask';
import { QuillModule } from 'ngx-quill';
import { merge, Subscription } from 'rxjs';

declare const bootstrap: any;

interface PagamentoEdicao {
  forma_pagamento: string;
  valor_informado: number;
}

@Component({
  selector: 'app-cadastrar',
  imports: [CommonModule, FormsModule, ReactiveFormsModule, NgxMaskDirective, CurrencyMaskModule, QuillModule, ImagemManagerComponent, MatAutocompleteModule, MatButtonModule, MatDatepickerModule, MatFormFieldModule, MatInputModule, MatSelectModule, MatRadioModule, MatTimepickerModule],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent implements OnInit, AfterViewInit, OnDestroy {
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private utilsService = inject(UtilsService);
  private avulsoService = inject(AvulsoService);
  private comercialService = inject(ComercialService);
  private loginService = inject(LoginService);
  private toastService = inject(ToastService);

  public id: number | null = null;
  private formBuilder = inject(FormBuilder);
  public tipo_atendimento: string[] = ['Remoto', 'Presencial'];
  public readonly statusAtendimento = [
    { id: 1, descricao: 'AGUARDANDO ATENDIMENTO' },
    { id: 5, descricao: 'AGENDADO' },
    { id: 2, descricao: 'EM ATENDIMENTO' },
    { id: 6, descricao: 'CONCLUÍDO' },
    { id: 3, descricao: 'FINALIZADO' },
    { id: 4, descricao: 'CANCELADO' }
  ];
  public executores = signal<any[]>([]);
  public listaExecutores = signal<any[]>([]);
  public executoresSelecionados: number[] = [];
  public mostrarOutro = signal(false);
  public outroNome = signal('');
  public inicioData: Date | null = null;
  public inicioHora: Date | null = null;
  public inicioHoraTexto = '';
  public fimData: Date | null = null;
  public fimHora: Date | null = null;
  public fimHoraTexto = '';
  public historicoObservacoes = '';
  public pagamentosEdicao: PagamentoEdicao[] = [];
  public clientesNomeEncontrados: Cliente[] = [];
  public clientesRazaoSocialEncontrados: Cliente[] = [];
  public readonly formasPagamentoDisponiveis = ['PIX', 'BOLETO', 'CARTAO_CREDITO', 'CARTAO_DEBITO', 'DINHEIRO'];
  private originalDataInicio = '';
  private originalDataFim = '';
  private ultimoCnpjConsultado = '';
  private ultimoDocumentoClienteConsultado = '';
  private movedModals: Array<{ element: HTMLElement; parent: ParentNode; nextSibling: Node | null }> = [];
  private autocompleteSubscriptions: Subscription[] = [];
  private timerBuscaNome: ReturnType<typeof setTimeout> | null = null;
  private timerBuscaRazaoSocial: ReturnType<typeof setTimeout> | null = null;

  @ViewChild('nomeClienteTrigger', { read: MatAutocompleteTrigger })
  private nomeClienteTrigger?: MatAutocompleteTrigger;

  @ViewChild('razaoSocialTrigger', { read: MatAutocompleteTrigger })
  private razaoSocialTrigger?: MatAutocompleteTrigger;

  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [{ value: '', disabled: true }],
    nome_cliente: ['', Validators.required],
    tipo_pessoa: ['f', Validators.required],
    cpf_cnpj: ['', [Validators.required, cpfCnpjValidator()]],
    ie: [''],
    razao_social: [''],
    contato: [''],
    tipo_atendimento: [''],
    status_atendimento: [1, Validators.required],
    data_inicio: ['', Validators.required],
    data_fim: ['', Validators.required],
    executores: ['', Validators.required],
    descricao: ['', Validators.required],
    cep: [''],
    endereco: [''],
    numero: [null, Validators.min(0)],
    complemento: [''],
    bairro: [''],
    cidade: [''],
    uf: [''],
    telefone: [''],
    celular: ['', this.apenasNumerosMinLength(11)],
    email: [''],
    forma_pagamento: [''],
    pagamentos: [[]],
    deslocamento: [null],
    valor_deslocamento: [null],
    total: [null],
    observacoes: [''],
    justificativa_alteracao_data: ['']
  }, { validators: [this.intervaloDatasValidator()] });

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

  readonly MAX_VALUE = 10000;
  private lastValidValues: Record<string, number> = { deslocamento: 0, valor_deslocamento: 0, total: 0 };

  constructor() {
    const idParam = this.activatedRoute.snapshot.queryParamMap.get('id');
    this.id = idParam ? Number(idParam) : null;
    this.cadastroForm.controls['id'].patchValue(this.id);
    if (this.id != null && this.id != undefined) {
      this.carregarAtendimentoAvulso();
    }
    this.consultarExecutores();
  }

  ngOnInit(): void {
    const km$ = this.cadastroForm.get('deslocamento')!.valueChanges;
    const valorKm$ = this.cadastroForm.get('valor_deslocamento')!.valueChanges;

    merge(km$, valorKm$).subscribe(() => {
      queueMicrotask(() => this.calcularTotal());
    });

  }

  ngAfterViewInit(): void {
    this.moverModaisParaBody(['modalJustificativaData', 'modalPagamentosAvulso']);
  }

  ngOnDestroy(): void {
    this.autocompleteSubscriptions.forEach(subscription => subscription.unsubscribe());
    if (this.timerBuscaNome) {
      clearTimeout(this.timerBuscaNome);
    }
    if (this.timerBuscaRazaoSocial) {
      clearTimeout(this.timerBuscaRazaoSocial);
    }
    this.restaurarModais();
  }

  public pesquisarClienteAoDigitar(campo: 'nome_cliente' | 'razao_social'): void {
    const timerAtual = campo === 'nome_cliente' ? this.timerBuscaNome : this.timerBuscaRazaoSocial;
    if (timerAtual) {
      clearTimeout(timerAtual);
    }

    const timer = setTimeout(() => this.buscarClientesAutocomplete(campo), 300);
    if (campo === 'nome_cliente') {
      this.timerBuscaNome = timer;
    } else {
      this.timerBuscaRazaoSocial = timer;
    }
  }

  public selecionarClienteAutocomplete(event: MatAutocompleteSelectedEvent, campo: 'nome_cliente' | 'razao_social'): void {
    const cliente = event.option.value as Cliente;
    if (!cliente) {
      return;
    }

    this.preencherClientePorDocumento(cliente);
    if (campo === 'razao_social') {
      this.cadastroForm.controls['razao_social'].patchValue(cliente.razao_social ?? cliente.nome, { emitEvent: false });
    }

    this.clientesNomeEncontrados = [];
    this.clientesRazaoSocialEncontrados = [];
  }

  public exibirNomeCliente(cliente: Cliente | string | null): string {
    return typeof cliente === 'string' ? cliente : cliente?.nome ?? '';
  }

  apenasNumerosMinLength(min: number) {
    return (control: any) => {
      const valor = control.value || '';
      const numeros = valor.replace(/\D/g, '');
      if (numeros.length === 0) return null;
      return numeros.length < min ? { minDigits: true } : null;
    };
  }

  onChangePreco(event: any) {
    const field = event.target.name;
    const control = this.cadastroForm.get(field);
    const value = control?.value ?? 0;

    if (value <= this.MAX_VALUE) {
      this.lastValidValues[field] = value;
    } else {
      control?.setValue(this.lastValidValues[field]);
      if (field === 'deslocamento' || field === 'valor_deslocamento') {
        this.calcularTotal();
      }
    }
  }

  public calcularTotal(): void {
    const km = Number(this.cadastroForm.get('deslocamento')?.value) || 0;
    const valorKm = Number(this.cadastroForm.get('valor_deslocamento')?.value) || 0;
    this.cadastroForm.get('total')?.setValue(km * valorKm, { emitEvent: false });
  }

  public get pagamentoMultiploAtivo(): boolean {
    return this.cadastroForm.get('forma_pagamento')?.value === 'MULTIPLO';
  }

  public get totalPagoInformado(): number {
    return this.pagamentosEdicao.reduce((total, pagamento) => total + Number(pagamento.valor_informado || 0), 0);
  }

  public get trocoPagamento(): number {
    return Number(Math.max(this.totalPagoInformado - this.totalAvulso, 0).toFixed(2));
  }

  public get saldoPagamento(): number {
    return Number(Math.max(this.totalAvulso - this.totalPagoInformado, 0).toFixed(2));
  }

  public get totalAvulso(): number {
    return Number(this.cadastroForm.get('total')?.value || 0);
  }

  public aoAlterarFormaPagamento(): void {
    if (!this.pagamentoMultiploAtivo) {
      this.pagamentosEdicao = [];
      this.sincronizarPagamentos();
      return;
    }

    if (!this.pagamentosEdicao.length) {
      this.pagamentosEdicao = [this.novoPagamentoEdicao()];
    }
    this.sincronizarPagamentos();
    this.abrirModalPagamentosAvulso();
  }

  public abrirModalPagamentosAvulso(): void {
    if (!this.pagamentoMultiploAtivo) {
      return;
    }

    if (!this.pagamentosEdicao.length) {
      this.pagamentosEdicao = [this.novoPagamentoEdicao()];
    }

    const modalElement = document.getElementById('modalPagamentosAvulso');
    if (!modalElement) {
      return;
    }

    bootstrap.Modal.getOrCreateInstance(modalElement).show();
  }

  public fecharModalPagamentosAvulso(): void {
    const modalElement = document.getElementById('modalPagamentosAvulso');
    if (!modalElement) {
      return;
    }

    bootstrap.Modal.getOrCreateInstance(modalElement).hide();
  }

  public adicionarPagamentoEdicao(): void {
    this.pagamentosEdicao = [...this.pagamentosEdicao, this.novoPagamentoEdicao()];
    this.sincronizarPagamentos();
  }

  public removerPagamentoEdicao(index: number): void {
    this.pagamentosEdicao = this.pagamentosEdicao.filter((_, currentIndex) => currentIndex !== index);
    if (!this.pagamentosEdicao.length) {
      this.pagamentosEdicao = [this.novoPagamentoEdicao()];
    }
    this.sincronizarPagamentos();
  }

  public confirmarPagamentosAvulso(): void {
    if (!this.validarPagamentosAvulso(true)) {
      return;
    }

    this.sincronizarPagamentos();
    this.fecharModalPagamentosAvulso();
  }

  onTipoPessoaChange(tipo: 'f' | 'j'): void {
    const cpfCnpj = this.cadastroForm.get('cpf_cnpj');
    const razao = this.cadastroForm.get('razao_social');
    const ie = this.cadastroForm.get('ie');

    cpfCnpj?.setValidators([Validators.required, cpfCnpjValidator()]);
    cpfCnpj?.setValue('');
    razao?.clearValidators();
    this.ultimoDocumentoClienteConsultado = '';

    if (tipo === 'j') {
      razao?.setValidators([Validators.required]);
    } else {
      razao?.setValue(null);
      this.ultimoCnpjConsultado = '';
      this.clientesRazaoSocialEncontrados = [];
    }

    ie?.clearValidators();
    ie?.updateValueAndValidity();
    cpfCnpj?.updateValueAndValidity();
    razao?.updateValueAndValidity();
  }

  public buscarCep() {
    const cep = this.cadastroForm.controls['cep'].value.replace(/\D/g, '');
    if (cep.length === 8) {
      this.utilsService.buscarEnderecoPorCep(cep).subscribe({
        next: response => {
          this.cadastroForm.controls['endereco'].patchValue(response.logradouro);
          this.cadastroForm.controls['bairro'].patchValue(response.bairro);
          this.cadastroForm.controls['cidade'].patchValue(response.localidade);
          this.cadastroForm.controls['uf'].patchValue(response.uf);
        },
        error: error => console.log(error)
      });
    }
  }

  public buscarCnpj() {
    if (this.cadastroForm.get('tipo_pessoa')?.value !== 'j') {
      return;
    }

    const cnpj = (this.cadastroForm.controls['cpf_cnpj'].value || '').replace(/\D/g, '');
    if (cnpj.length !== 14 || cnpj === this.ultimoCnpjConsultado) {
      return;
    }

    this.ultimoCnpjConsultado = cnpj;
    this.utilsService.buscarDadosPorCnpj(cnpj).subscribe({
      next: (response) => {
        const estabelecimento = response?.estabelecimento ?? {};
        const estado = estabelecimento?.estado ?? {};
        const cidade = estabelecimento?.cidade ?? {};

        this.cadastroForm.controls['razao_social'].patchValue(response?.razao_social ?? '');
        this.cadastroForm.controls['nome_cliente'].patchValue(estabelecimento?.nome_fantasia ?? response?.razao_social ?? '');
        this.cadastroForm.controls['cep'].patchValue(this.formatarCep(estabelecimento?.cep));
        this.cadastroForm.controls['endereco'].patchValue(this.montarLogradouro(estabelecimento));
        this.cadastroForm.controls['numero'].patchValue(this.converterNumero(estabelecimento?.numero));
        this.cadastroForm.controls['complemento'].patchValue(estabelecimento?.complemento ?? '');
        this.cadastroForm.controls['bairro'].patchValue(estabelecimento?.bairro ?? '');
        this.cadastroForm.controls['cidade'].patchValue(cidade?.nome ?? '');
        this.cadastroForm.controls['uf'].patchValue(estado?.sigla ?? '');
        this.cadastroForm.controls['telefone'].patchValue(this.montarTelefone(estabelecimento?.ddd1, estabelecimento?.telefone1));
        this.cadastroForm.controls['email'].patchValue(estabelecimento?.email ?? '');
      },
      error: () => {
        this.ultimoCnpjConsultado = '';
      }
    });
  }

  public aoAlterarDocumento() {
    const documento = this.normalizarDocumento(this.cadastroForm.controls['cpf_cnpj'].value);
    const tamanhoEsperado = this.cadastroForm.get('tipo_pessoa')?.value === 'j' ? 14 : 11;

    if (documento.length !== tamanhoEsperado) {
      this.ultimoDocumentoClienteConsultado = '';
      return;
    }

    if (documento === this.ultimoDocumentoClienteConsultado) {
      return;
    }

    this.ultimoDocumentoClienteConsultado = documento;
    this.comercialService.buscarClientePorDocumento(
      documento, this.cadastroForm.get('tipo_pessoa')?.value === 'j' ? 'j' : 'f'
    ).subscribe({
      next: cliente => {
        if (cliente) {
          this.preencherClientePorDocumento(cliente);
          return;
        }

        this.preencherDadosPorCnpjSeNecessario(documento);
      },
      error: () => {
        this.ultimoDocumentoClienteConsultado = '';
        this.preencherDadosPorCnpjSeNecessario(documento);
      }
    });
  }

  public consultarExecutores() {
    this.loginService.buscarTodos().subscribe({
      next: response => this.executores.set(response),
      error: error => console.log(error)
    });
  }

  public aoSelecionarExecutores(ids: number[]): void {
    this.executoresSelecionados = ids;
    const selecionados = this.executores().filter(executor => ids.includes(executor.id));
    const nomeOutro = this.outroNome().trim();
    this.mostrarOutro.set(ids.includes(0));
    this.listaExecutores.set(
      ids.includes(0) && nomeOutro
        ? [...selecionados, { id: 0, nome: nomeOutro }]
        : selecionados
    );
    this.atualizarExecutoresForm();
  }

  public validarDocumentoAoSair(): void {
    const control = this.cadastroForm.controls['cpf_cnpj'];
    control.markAsTouched();
    control.updateValueAndValidity();
    if (control.valid) this.aoAlterarDocumento();
  }

  public atualizarOutroExecutor(nome: string): void {
    this.outroNome.set(nome);
    this.aoSelecionarExecutores(this.executoresSelecionados);
  }

  private atualizarExecutoresForm() {
    const lista = this.listaExecutores();
    this.cadastroForm.controls['executores'].patchValue(
      lista.length ? JSON.stringify(lista) : ''
    );
  }

  public carregarAtendimentoAvulso() {
    this.avulsoService.buscarPorId(this.id).subscribe({
      next: response => {
        this.cadastroForm.controls['id'].patchValue(response.id);
        this.cadastroForm.controls['nome_cliente'].patchValue(response.nome_cliente);
        this.cadastroForm.controls['razao_social'].patchValue(response.razao_social);
        this.cadastroForm.controls['tipo_pessoa'].patchValue(response.tipo_pessoa);
        this.cadastroForm.controls['cpf_cnpj'].patchValue(response.cpf_cnpj);
        this.cadastroForm.controls['ie'].patchValue(response.ie);
        this.definirDataHora('inicio', response.data_inicio);
        this.definirDataHora('fim', response.data_fim);
        this.cadastroForm.controls['descricao'].patchValue(response.descricao);
        this.cadastroForm.controls['tipo_atendimento'].patchValue(response.tipo_atendimento);
        this.cadastroForm.controls['executores'].patchValue(response.executores);
        this.cadastroForm.controls['cep'].patchValue(response.cep);
        this.cadastroForm.controls['endereco'].patchValue(response.endereco);
        this.cadastroForm.controls['numero'].patchValue(response.numero || null);
        this.cadastroForm.controls['complemento'].patchValue(response.complemento);
        this.cadastroForm.controls['bairro'].patchValue(response.bairro);
        this.cadastroForm.controls['cidade'].patchValue(response.cidade);
        this.cadastroForm.controls['uf'].patchValue(response.uf);
        this.cadastroForm.controls['telefone'].patchValue(response.telefone);
        this.cadastroForm.controls['celular'].patchValue(response.celular);
        this.cadastroForm.controls['contato'].patchValue(response.contato);
        this.cadastroForm.controls['email'].patchValue(response.email);
        this.cadastroForm.controls['forma_pagamento'].patchValue(this.normalizarFormaPagamento(response.forma_pagamento || ''));
        this.pagamentosEdicao = (response.pagamentos || []).map((pagamento) => ({
          forma_pagamento: this.normalizarFormaPagamento(pagamento.forma_pagamento || 'PIX'),
          valor_informado: Number(pagamento.valor_pago || 0)
        }));
        this.sincronizarPagamentos();
        this.cadastroForm.controls['deslocamento'].patchValue(response.deslocamento, { emitEvent: false });
        this.cadastroForm.controls['valor_deslocamento'].patchValue(response.valor_deslocamento, { emitEvent: false });
        this.cadastroForm.controls['total'].patchValue(response.total, { emitEvent: false });
        this.historicoObservacoes = response.observacoes ?? '';
        this.cadastroForm.controls['observacoes'].patchValue('');
        this.cadastroForm.controls['justificativa_alteracao_data'].patchValue('');
        const executoresSalvos = JSON.parse(response.executores || '[]');
        this.listaExecutores.set(Array.isArray(executoresSalvos) ? executoresSalvos : []);
        this.executoresSelecionados = this.listaExecutores().map(executor => executor.id);
        const outro = this.listaExecutores().find(executor => executor.id === 0);
        this.outroNome.set(outro?.nome ?? '');
        this.mostrarOutro.set(this.executoresSelecionados.includes(0));
        this.sincronizarDatas();
        this.atualizarDatasOriginais();
      },
      error: error => console.log(error)
    });
  }

  public cadastrarAtualizarAvulso() {
    if (this.verificarFormularioValido()) {
      if (this.id !== null && this.id !== undefined) {
        if (this.possuiAlteracaoDataHorario()) {
          this.abrirModalJustificativa();
          return;
        }
        this.cadastroForm.controls['justificativa_alteracao_data'].patchValue('');
        this.atualizar();
        return;
      }
      this.cadastrar();
    }
  }

  public confirmarJustificativaAlteracao() {
    const justificativa = (this.cadastroForm.controls['justificativa_alteracao_data'].value || '').trim();
    if (!justificativa) {
      this.cadastroForm.controls['justificativa_alteracao_data'].markAsTouched();
      return;
    }

    this.fecharModalJustificativa();
    this.atualizar();
  }

  verificarFormularioValido() {
    this.sincronizarDatas();
    this.sincronizarPagamentos();
    const form = this.cadastroForm;
    Object.keys(form.controls).forEach(campo => {
      const control = form.get(campo);
      control?.markAsTouched();
      control?.updateValueAndValidity();
    });

    if (!this.inicioData || !this.inicioHora || !this.fimData || !this.fimHora) {
      this.toastService.warning('Preencha data e hora de inicio e fim antes de salvar.');
      return false;
    }

    if (!this.validarPagamentosAvulso()) {
      return false;
    }

    if (form.invalid) {
      this.toastService.warning(this.obterMensagemFormularioInvalido());
      window.scrollTo({ top: 0, behavior: 'smooth' });
      return false;
    }
    return true;
  }

  public cadastrar() {
    this.sincronizarDatas();
    this.sincronizarPagamentos();
    this.cadastroForm.controls['justificativa_alteracao_data'].patchValue('');
    this.avulsoService.cadastrarAvulso(this.cadastroForm).subscribe({
      next: (idCriado) => {
        this.id = Number(idCriado || 0) || null;
        this.cadastroForm.controls['id'].patchValue(this.id);
        this.toastService.success('Dados cadastrados com sucesso!');
        this.navegarAposSalvar();
      },
      error: err => this.toastService.error(getHttpErrorMessage(err, 'Erro ao cadastrar o atendimento avulso!'))
    });
  }

  public atualizar() {
    this.sincronizarDatas();
    this.sincronizarPagamentos();
    this.avulsoService.atualizarAvulso(this.cadastroForm).subscribe({
      next: () => {
        this.toastService.success('Dados atualizados com sucesso!');
        this.navegarAposSalvar();
      },
      error: err => this.toastService.error(getHttpErrorMessage(err, 'Erro ao atualizar o atendimento avulso!'))
    });
  }

  public onInicioDataChange(value: unknown) { this.inicioData = this.parseDateOnlyValue(value); this.ajustarHoraFimSeNecessario(); this.sincronizarDatas(); }
  public onInicioHoraChange(value: Date | null) { this.inicioHora = value; this.ajustarHoraFimSeNecessario(); this.sincronizarDatas(); }
  public onFimDataChange(value: unknown) { this.fimData = this.parseDateOnlyValue(value); this.ajustarHoraFimSeNecessario(); this.sincronizarDatas(); }
  public onFimHoraChange(value: Date | null) { this.fimHora = value; this.ajustarHoraFimSeNecessario(); this.sincronizarDatas(); }
  public onInicioHoraPickerChange(value: Date | null): void { this.inicioHora = value; this.inicioHoraTexto = formatDateToTimeText(value); this.ajustarHoraFimSeNecessario(); this.sincronizarDatas(); }
  public onFimHoraPickerChange(value: Date | null): void { this.fimHora = value; this.fimHoraTexto = formatDateToTimeText(value); this.ajustarHoraFimSeNecessario(); this.sincronizarDatas(); }
  public onTimeInput(event: Event, campo: 'inicio' | 'fim'): void { this.aplicarDigitacaoHora(event, campo, false); }
  public onTimeBlur(event: Event, campo: 'inicio' | 'fim'): void {
    this.aplicarDigitacaoHora(event, campo, true);
    queueMicrotask(() => this.aplicarDigitacaoHora(event, campo, true));
  }

  public getMinFimData(): Date | null {
    return this.inicioData;
  }

  public getMinFimHora(): Date | null {
    if (!this.inicioData || !this.fimData) {
      return null;
    }
    return this.startOfDay(this.inicioData).getTime() === this.startOfDay(this.fimData).getTime() ? this.inicioHora : null;
  }

  public redirecionar() {
    this.router.navigate([`/avulsos/detalhes/${this.id}`]);
  }

  private navegarAposSalvar() {
    this.fecharModalJustificativa();
    document.body.classList.remove('modal-open');
    document.querySelectorAll('.modal-backdrop').forEach(backdrop => backdrop.remove());
    this.redirecionar();
  }

  public limparFormulario() {
    if (this.id !== null && this.id !== undefined) {
      this.carregarAtendimentoAvulso();
    } else {
      this.cadastroForm.reset();
      this.cadastroForm.controls['tipo_pessoa'].patchValue('f');
      this.cadastroForm.controls['status_atendimento'].patchValue(1);
      this.cadastroForm.controls['observacoes'].patchValue('');
      this.cadastroForm.controls['justificativa_alteracao_data'].patchValue('');
      this.inicioData = null;
      this.inicioHora = null;
      this.inicioHoraTexto = '';
      this.fimData = null;
      this.fimHora = null;
      this.fimHoraTexto = '';
      this.historicoObservacoes = '';
      this.originalDataInicio = '';
      this.originalDataFim = '';
      this.ultimoDocumentoClienteConsultado = '';
      this.ultimoCnpjConsultado = '';
      this.pagamentosEdicao = [];
      this.cadastroForm.controls['forma_pagamento'].patchValue('');
      this.cadastroForm.controls['pagamentos'].patchValue([]);
      this.listaExecutores.set([]);
      this.executoresSelecionados = [];
      this.outroNome.set('');
      this.mostrarOutro.set(false);
      this.atualizarExecutoresForm();
    }
  }

  private moverModaisParaBody(ids: string[]): void {
    ids.forEach(id => {
      const modal = document.getElementById(id);
      const parent = modal?.parentNode;
      if (!modal || !parent || parent === document.body) {
        return;
      }

      this.movedModals.push({ element: modal, parent, nextSibling: modal.nextSibling });
      document.body.appendChild(modal);
    });
  }

  private restaurarModais(): void {
    this.movedModals.forEach(({ element, parent, nextSibling }) => {
      if (nextSibling && parent.contains(nextSibling)) {
        parent.insertBefore(element, nextSibling);
      } else {
        parent.appendChild(element);
      }
    });
  }

  private possuiAlteracaoDataHorario(): boolean {
    this.sincronizarDatas();
    return this.cadastroForm.controls['data_inicio'].value !== this.originalDataInicio
      || this.cadastroForm.controls['data_fim'].value !== this.originalDataFim;
  }

  private atualizarDatasOriginais(): void {
    this.originalDataInicio = this.cadastroForm.controls['data_inicio'].value ?? '';
    this.originalDataFim = this.cadastroForm.controls['data_fim'].value ?? '';
  }

  private abrirModalJustificativa(): void {
    this.cadastroForm.controls['justificativa_alteracao_data'].patchValue('');
    const modalElement = document.getElementById('modalJustificativaData');
    if (!modalElement) {
      return;
    }
    bootstrap.Modal.getOrCreateInstance(modalElement).show();
  }

  private fecharModalJustificativa(): void {
    const modalElement = document.getElementById('modalJustificativaData');
    if (!modalElement) {
      return;
    }
    bootstrap.Modal.getOrCreateInstance(modalElement).hide();
  }

  private sincronizarDatas(): void {
    this.cadastroForm.controls['data_inicio'].patchValue(this.buildPayloadDate(this.inicioData, this.inicioHora), { emitEvent: false });
    this.cadastroForm.controls['data_fim'].patchValue(this.buildPayloadDate(this.fimData, this.fimHora), { emitEvent: false });
    this.cadastroForm.updateValueAndValidity({ emitEvent: false });
  }

  private definirDataHora(prefixo: 'inicio' | 'fim', value: unknown): void {
    const parsed = this.parseDateTimeValue(value);
    if (!parsed) {
      return;
    }

    const data = this.startOfDay(parsed);
    const hora = new Date();
    hora.setHours(parsed.getHours(), parsed.getMinutes(), 0, 0);

    if (prefixo === 'inicio') {
      this.inicioData = data;
      this.inicioHora = hora;
      this.inicioHoraTexto = formatDateToTimeText(hora);
      return;
    }

    this.fimData = data;
    this.fimHora = hora;
    this.fimHoraTexto = formatDateToTimeText(hora);
  }

  private buildPayloadDate(data: Date | null, hora: Date | null): string {
    if (!data || !hora) {
      return '';
    }
    const merged = new Date(data);
    merged.setHours(hora.getHours(), hora.getMinutes(), 0, 0);
    return this.utilsService.formatarDatas(merged);
  }

  private ajustarHoraFimSeNecessario(): void {
    if (!this.inicioData || !this.inicioHora || !this.fimData || !this.fimHora) {
      return;
    }

    const mesmoDia = this.startOfDay(this.inicioData).getTime() === this.startOfDay(this.fimData).getTime();
    if (!mesmoDia) {
      return;
    }

    const inicioMinutos = this.inicioHora.getHours() * 60 + this.inicioHora.getMinutes();
    const fimMinutos = this.fimHora.getHours() * 60 + this.fimHora.getMinutes();

    if (fimMinutos < inicioMinutos) {
      this.fimHora = null;
      this.fimHoraTexto = '';
    }
  }

  private intervaloDatasValidator(): ValidatorFn {
    return (control: AbstractControl): ValidationErrors | null => {
      const inicio = this.parseDateTimeValue(control.get('data_inicio')?.value);
      const fim = this.parseDateTimeValue(control.get('data_fim')?.value);
      if (!inicio || !fim) {
        return null;
      }
      return inicio.getTime() > fim.getTime() ? { intervaloInvalido: true } : null;
    };
  }

  private parseDateTimeValue(value: unknown): Date | null {
    if (!value) return null;
    if (value instanceof Date) return isNaN(value.getTime()) ? null : value;
    if (typeof value === 'string') {
      const parsedBrazilian = this.parseBrazilianDateString(value);
      if (parsedBrazilian) {
        return parsedBrazilian;
      }

      const normalized = value.includes('T') ? value : value.replace(' ', 'T');
      const parsed = new Date(normalized);
      return isNaN(parsed.getTime()) ? null : parsed;
    }
    return null;
  }

  private parseDateOnlyValue(value: unknown): Date | null {
    const parsed = this.parseDateTimeValue(value);
    return parsed ? this.startOfDay(parsed) : null;
  }

  private parseBrazilianDateString(value: string): Date | null {
    const trimmed = value.trim();
    const match = trimmed.match(/^(\d{2})\/(\d{2})\/(\d{4})(?:\s+(\d{2}):(\d{2}))?$/);
    if (!match) {
      return null;
    }

    const [, dia, mes, ano, hora = '00', minuto = '00'] = match;
    const parsed = new Date(Number(ano), Number(mes) - 1, Number(dia), Number(hora), Number(minuto), 0, 0);

    if (
      parsed.getFullYear() !== Number(ano)
      || parsed.getMonth() !== Number(mes) - 1
      || parsed.getDate() !== Number(dia)
    ) {
      return null;
    }

    return parsed;
  }

  private startOfDay(data: Date): Date {
    const clone = new Date(data);
    clone.setHours(0, 0, 0, 0);
    return clone;
  }

  private aplicarDigitacaoHora(event: Event, campo: 'inicio' | 'fim', finalizar: boolean): void {
    const input = event.target as HTMLInputElement | null;
    const resultado = finalizar ? formatTimeOnBlur(input?.value ?? '') : formatTimeOnTyping(input?.value ?? '');
    if (input) {
      input.value = resultado.displayValue;
    }

    if (campo === 'inicio') {
      this.inicioHoraTexto = resultado.displayValue;
      this.inicioHora = resultado.parsedDate;
    } else {
      this.fimHoraTexto = resultado.displayValue;
      this.fimHora = resultado.parsedDate;
    }

    this.ajustarHoraFimSeNecessario();
    this.sincronizarDatas();
  }

  private montarLogradouro(estabelecimento: any): string {
    const tipo = estabelecimento?.tipo_logradouro ?? '';
    const logradouro = estabelecimento?.logradouro ?? '';
    return [tipo, logradouro].filter(Boolean).join(' ').trim();
  }

  private converterNumero(numero: string | null | undefined): number | null {
    if (!numero) {
      return null;
    }

    const apenasDigitos = String(numero).replace(/\D/g, '');
    return apenasDigitos ? Number(apenasDigitos) : null;
  }

  private formatarCep(cep: string | null | undefined): string {
    const apenasDigitos = (cep ?? '').replace(/\D/g, '');
    if (apenasDigitos.length !== 8) {
      return '';
    }

    return `${apenasDigitos.slice(0, 2)}.${apenasDigitos.slice(2, 5)}-${apenasDigitos.slice(5)}`;
  }

  private montarTelefone(ddd: string | null | undefined, telefone: string | null | undefined): string {
    const dddNumerico = (ddd ?? '').replace(/\D/g, '');
    const telefoneNumerico = (telefone ?? '').replace(/\D/g, '');

    if (!dddNumerico || !telefoneNumerico) {
      return '';
    }

    if (telefoneNumerico.length === 8) {
      return `(${dddNumerico}) ${telefoneNumerico.slice(0, 4)}-${telefoneNumerico.slice(4)}`;
    }

    if (telefoneNumerico.length === 9) {
      return `(${dddNumerico}) ${telefoneNumerico.slice(0, 5)}-${telefoneNumerico.slice(5)}`;
    }

    return `(${dddNumerico}) ${telefoneNumerico}`;
  }

  private normalizarDocumento(value: string | null | undefined): string {
    return (value ?? '').replace(/\D/g, '');
  }

  private sincronizarPagamentos(): void {
    const pagamentos = this.pagamentoMultiploAtivo
      ? this.pagamentosEdicao
          .filter((pagamento) => pagamento.forma_pagamento && Number(pagamento.valor_informado || 0) > 0)
          .map((pagamento) => ({
            forma_pagamento: pagamento.forma_pagamento,
            valor_pago: Number(pagamento.valor_informado || 0)
          }))
      : [];

    this.cadastroForm.controls['pagamentos'].patchValue(pagamentos, { emitEvent: false });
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

  private validarPagamentosAvulso(exibirToast = true): boolean {
    if (!this.pagamentoMultiploAtivo) {
      return true;
    }

    if (!this.pagamentosEdicao.some((pagamento) => Number(pagamento.valor_informado || 0) > 0)) {
      if (exibirToast) {
        this.toastService.warning('Informe ao menos um pagamento para registrar a ordem de servico.');
      }
      this.abrirModalPagamentosAvulso();
      return false;
    }

    if (this.saldoPagamento > 0) {
      if (exibirToast) {
        this.toastService.warning('Os pagamentos informados ainda nao cobrem o total da ordem de servico.');
      }
      this.abrirModalPagamentosAvulso();
      return false;
    }

    return true;
  }

  private preencherClientePorDocumento(cliente: Cliente): void {
    this.cadastroForm.controls['nome_cliente'].patchValue(cliente.nome ?? '');
    this.cadastroForm.controls['cpf_cnpj'].patchValue(cliente.documento ?? '');
    if (this.cadastroForm.get('tipo_pessoa')?.value === 'j') {
      this.cadastroForm.controls['razao_social'].patchValue(cliente.razao_social ?? '');
      this.cadastroForm.controls['ie'].patchValue(cliente.ie ?? '');
    }
    this.cadastroForm.controls['cep'].patchValue(cliente.cep ?? '');
    this.cadastroForm.controls['endereco'].patchValue(cliente.endereco ?? '');
    this.cadastroForm.controls['numero'].patchValue(cliente.numero ?? null);
    this.cadastroForm.controls['complemento'].patchValue(cliente.complemento ?? '');
    this.cadastroForm.controls['bairro'].patchValue(cliente.bairro ?? '');
    this.cadastroForm.controls['cidade'].patchValue(cliente.cidade ?? '');
    this.cadastroForm.controls['uf'].patchValue(cliente.uf ?? '');
    this.cadastroForm.controls['telefone'].patchValue(cliente.telefone ?? '');
    this.cadastroForm.controls['celular'].patchValue(cliente.celular ?? '');
    this.cadastroForm.controls['email'].patchValue(cliente.email ?? '');
    this.cadastroForm.controls['contato'].patchValue(cliente.contato ?? '');
  }

  private buscarClientesAutocomplete(campo: 'nome_cliente' | 'razao_social'): void {
    const valor = this.cadastroForm.controls[campo].value;
    const termo = typeof valor === 'string' ? valor.trim() : '';
    if (termo.length < 2) {
      if (campo === 'nome_cliente') {
        this.clientesNomeEncontrados = [];
      } else {
        this.clientesRazaoSocialEncontrados = [];
      }
      return;
    }

    const tipoPessoa = this.cadastroForm.get('tipo_pessoa')?.value === 'j' ? 'j' : 'f';
    const subscription = this.comercialService.buscarCliente(termo, tipoPessoa).subscribe({
      next: clientes => {
        const resultados = Array.isArray(clientes) ? clientes : [];
        if (campo === 'nome_cliente') {
          this.clientesNomeEncontrados = resultados;
        } else {
          this.clientesRazaoSocialEncontrados = resultados;
        }

        if (resultados.length) {
          setTimeout(() => {
            const trigger = campo === 'nome_cliente' ? this.nomeClienteTrigger : this.razaoSocialTrigger;
            trigger?.openPanel();
          });
        }
      },
      error: () => {
        if (campo === 'nome_cliente') {
          this.clientesNomeEncontrados = [];
        } else {
          this.clientesRazaoSocialEncontrados = [];
        }
      }
    });

    this.autocompleteSubscriptions.push(subscription);
  }

  private preencherDadosPorCnpjSeNecessario(documento: string): void {
    if (this.cadastroForm.get('tipo_pessoa')?.value !== 'j' || documento.length !== 14) {
      return;
    }

    this.ultimoCnpjConsultado = '';
    this.buscarCnpj();
  }

  private obterMensagemFormularioInvalido(): string {
    if (this.cadastroForm.controls['nome_cliente'].invalid) {
      return 'Informe o nome do cliente.';
    }

    if (this.cadastroForm.controls['cpf_cnpj'].invalid) {
      if (this.cadastroForm.controls['cpf_cnpj'].hasError('documentoInvalido')) {
        return this.cadastroForm.get('tipo_pessoa')?.value === 'j'
          ? 'Informe um CNPJ válido.'
          : 'Informe um CPF válido.';
      }
      return this.cadastroForm.get('tipo_pessoa')?.value === 'j'
        ? 'Informe o CNPJ do cliente.'
        : 'Informe o CPF do cliente.';
    }

    if (this.cadastroForm.controls['razao_social'].invalid) {
      return 'Informe a razao social.';
    }

    if (this.cadastroForm.controls['executores'].invalid) {
      return 'Selecione ao menos um executor.';
    }

    if (this.cadastroForm.controls['descricao'].invalid) {
      return 'Informe a descricao da ordem de servico.';
    }

    if (this.cadastroForm.controls['celular'].hasError('minDigits')) {
      return 'O celular deve conter ao menos 11 digitos.';
    }

    if (this.cadastroForm.hasError('intervaloInvalido')) {
      return 'A data/hora final nao pode ser menor que a inicial.';
    }

    return 'Revise os campos obrigatorios antes de salvar.';
  }
}
