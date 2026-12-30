import { TIPOS_ATENDIMENTO } from '../../../shared/tipos-atendimento';
import { CodigoInternoPipe } from '@utils/codigo';
import { ExecutoresComponent,normalizarExecutores } from '@components/executores/executores.component';
﻿import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { RouterLink } from '@angular/router';
import { SelecionarClienteComponent } from './selecionar-cliente.component';
import { Cliente, codigoDoCliente } from '@models/cliente';
import { AbstractControl, FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatTimepickerModule } from '@angular/material/timepicker';
import { ActivatedRoute, Router } from '@angular/router';
import { ImagemManagerComponent } from '@components/imagem-manager/imagem-manager.component';
import { AvulsoService } from '@services/avulso.service';
import { LoginService } from '@services/login.service';
import { ToastService } from '@services/toast.service';
import { UtilsService } from '@services/utils.service';
import { getHttpErrorMessage } from 'app/utils/http-error.util';
import { formatDateToTimeText, formatTimeOnBlur, formatTimeOnTyping } from 'app/utils/time-input.util';
import { QuillModule } from 'ngx-quill';

declare const bootstrap: any;

@Component({
  selector: 'app-cadastrar',
  imports: [CodigoInternoPipe, ExecutoresComponent,CommonModule, FormsModule, ReactiveFormsModule, QuillModule, ImagemManagerComponent, RouterLink, MatButtonModule, MatDatepickerModule, MatFormFieldModule, MatInputModule, MatSelectModule, MatTimepickerModule],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent implements OnInit, AfterViewInit, OnDestroy {
  private readonly dialog = inject(MatDialog);

  selecionarCliente() {
    if (this.vinculadaChamado) return;
    this.dialog.open<SelecionarClienteComponent, void, Cliente>(SelecionarClienteComponent, {
      width: '660px', maxWidth: '96vw', maxHeight: '90dvh', ariaLabel: 'Selecionar cliente'
    }).afterClosed().subscribe(cliente => {
      if (cliente) this.cadastroForm.patchValue({
        codigo_cliente: codigoDoCliente(cliente),
        tipo_pessoa: cliente.id < 0 ? 'j' : 'f',
        nome_cliente: (cliente.nome || cliente.razao_social || '').toUpperCase()
      });
    });
  }

  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private utilsService = inject(UtilsService);
  private avulsoService = inject(AvulsoService);
  private loginService = inject(LoginService);
  private toastService = inject(ToastService);

  public id: number | null = null;
  private formBuilder = inject(FormBuilder);
  public readonly tipo_atendimento = TIPOS_ATENDIMENTO;
  public readonly statusAtendimento = [
    { id: 1, descricao: 'AGUARDANDO ATENDIMENTO' },
    { id: 5, descricao: 'AGENDADO' },
    { id: 2, descricao: 'EM ATENDIMENTO' },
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
  private originalDataInicio = '';
  private originalDataFim = '';
  private movedModals: Array<{ element: HTMLElement; parent: ParentNode; nextSibling: Node | null }> = [];
  readonly camposOs = [
    { chave: 'descricao', nome: 'Descrição da solicitação' },
    { chave: 'laudo_tecnico', nome: 'Laudo técnico' },
    { chave: 'solucao_problema', nome: 'Solução do problema' },
    { chave: 'observacoes_cliente', nome: 'Observações' }
  ] as const;
  private readonly textosOriginais = new Map<string, string>();
  readonly contadores: Record<string, number> = {};
  readonly limiteTexto = 500;

  private limiteOs(chave: string): ValidatorFn {
    return controle => {
      const html = controle.value || '';
      const modelo = document.createElement('template');
      modelo.innerHTML = html;
      const blocos = Array.from(modelo.content.querySelectorAll('p,li,pre,blockquote'));
      const texto = blocos.length ? blocos.map(el => el.textContent).join('\n') : modelo.content.textContent || '';
      this.contadores[chave] = Array.from(texto).length;
      if (html === this.textosOriginais.get(chave)) return null;
      return this.contadores[chave] > this.limiteTexto || texto.split('\n').length > 4
        ? {limiteOs: true} : null;
    };
  }

  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [{ value: '', disabled: true }],
    codigo_cliente: [null, [Validators.required, Validators.min(1)]],
    nome_cliente: [''],
    tipo_pessoa: ['f', Validators.required],
    tipo_atendimento: [''],
    prioridade:['MEDIA'],
    status_atendimento: [1, Validators.required],
    data_inicio: [null as string | null],
    data_fim: [null as string | null],
    executores: ['[]'],
    titulo: ['', Validators.maxLength(120)],
    descricao: ['', [Validators.required, this.limiteOs('descricao')]],
    laudo_tecnico: ['', this.limiteOs('laudo_tecnico')],
    solucao_problema: ['', this.limiteOs('solucao_problema')],
    observacoes_cliente: ['', this.limiteOs('observacoes_cliente')],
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
  }

  ngAfterViewInit(): void {
    this.moverModaisParaBody(['modalJustificativaData']);
  }

  ngOnDestroy(): void {
    this.restaurarModais();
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

  public receberExecutores(lista: any[]): void {
    this.listaExecutores.set(lista);
    this.cadastroForm.controls['executores'].patchValue(JSON.stringify(lista));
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

  public atualizarOutroExecutor(nome: string): void {
    this.outroNome.set(nome);
    this.aoSelecionarExecutores(this.executoresSelecionados);
  }

  private atualizarExecutoresForm() {
    const lista = this.listaExecutores();
    this.cadastroForm.controls['executores'].patchValue(
      JSON.stringify(lista)
    );
  }

  public carregarAtendimentoAvulso() {
    this.avulsoService.buscarPorId(this.id).subscribe({
      next: response => {
        this.cadastroForm.controls['id'].patchValue(response.id);
        this.cadastroForm.patchValue({ codigo_cliente: response.codigo_cliente,
          nome_cliente: response.nome_cliente || response.razao_social, tipo_pessoa: response.tipo_pessoa });
        this.vinculadaChamado = !!response.id_chamado;
        this.cadastroForm.controls['status_atendimento'].patchValue(response.status_atendimento);
        this.definirDataHora('inicio', response.data_inicio);
        this.definirDataHora('fim', response.data_fim);
        for (const {chave} of this.camposOs) {
          const html = response[chave] ?? '';
          this.textosOriginais.set(chave, html);
          this.cadastroForm.controls[chave].patchValue(html);
        }
        this.cadastroForm.controls['tipo_atendimento'].patchValue(response.tipo_atendimento);
        this.cadastroForm.controls['prioridade'].patchValue(response.prioridade||'MEDIA');
        this.cadastroForm.controls['executores'].patchValue(response.executores);
        this.cadastroForm.controls['email'].patchValue(response.email);

        this.cadastroForm.controls['deslocamento'].patchValue(response.deslocamento, { emitEvent: false });
        this.cadastroForm.controls['valor_deslocamento'].patchValue(response.valor_deslocamento, { emitEvent: false });
        this.cadastroForm.controls['total'].patchValue(response.total, { emitEvent: false });
        this.historicoObservacoes = response.observacoes ?? '';
        this.cadastroForm.controls['observacoes'].patchValue('');
        this.cadastroForm.controls['justificativa_alteracao_data'].patchValue('');
        const executoresSalvos = JSON.parse(response.executores || '[]');
        this.listaExecutores.set(normalizarExecutores(Array.isArray(executoresSalvos) ? executoresSalvos : []));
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

  vinculadaChamado = false;

  get exibirInicio(): boolean {
    return this.vinculadaChamado || !!this.originalDataInicio ||
      [2, 3, 5, 6].includes(Number(this.cadastroForm.controls['status_atendimento'].value));
  }

  get exibirFim(): boolean {
    return this.vinculadaChamado || !!this.originalDataFim ||
      [3, 6].includes(Number(this.cadastroForm.controls['status_atendimento'].value));
  }

  verificarFormularioValido() {
    this.sincronizarDatas();
    const form = this.cadastroForm;
    Object.keys(form.controls).forEach(campo => {
      const control = form.get(campo);
      control?.markAsTouched();
      control?.updateValueAndValidity();
    });

    if (this.vinculadaChamado && (!this.inicioData || !this.inicioHora || !this.fimData || !this.fimHora)) {
      this.toastService.warning('Preencha data e hora de inicio e fim antes de salvar.');
      return false;
    }


    if ((this.exibirInicio && !!this.inicioData !== !!this.inicioHora) ||
        (this.exibirFim && !!this.fimData !== !!this.fimHora)) {
      this.toastService.warning('Informe a data e a hora juntas ou deixe ambas em branco.');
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
    this.router.navigate([`/ordens-servico/detalhes/${this.id}`]);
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
      this.cadastroForm.controls['prioridade'].patchValue('MEDIA');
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
    return (this.cadastroForm.controls['data_inicio'].value ?? '') !== this.originalDataInicio
      || (this.cadastroForm.controls['data_fim'].value ?? '') !== this.originalDataFim;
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
    this.cadastroForm.controls['data_inicio'].patchValue(this.exibirInicio ? this.buildPayloadDate(this.inicioData, this.inicioHora) : null, { emitEvent: false });
    this.cadastroForm.controls['data_fim'].patchValue(this.exibirFim ? this.buildPayloadDate(this.fimData, this.fimHora) : null, { emitEvent: false });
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

  private buildPayloadDate(data: Date | null, hora: Date | null): string | null {
    if (!data || !hora) {
      return null;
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

  private obterMensagemFormularioInvalido(): string {
    const campo = this.camposOs.find(c => this.cadastroForm.controls[c.chave].hasError('limiteOs'));
    if (campo) return campo.nome + ' excede o limite de ' + this.limiteTexto + ' caracteres ou quatro linhas.';
    if (this.cadastroForm.controls['codigo_cliente'].invalid) return 'Selecione um cliente para a ordem de serviço.';
    if (this.cadastroForm.controls['executores'].invalid) {
      return 'Selecione ao menos um executor.';
    }

    if (this.cadastroForm.controls['descricao'].invalid) {
      return 'Informe a descrição da solicitação.';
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
