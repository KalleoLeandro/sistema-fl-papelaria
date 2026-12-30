import { TIPOS_ATENDIMENTO } from '../../../../shared/tipos-atendimento';
import { CabecalhoOrdenavelComponent, OrdenacaoTabela } from '../../../../shared/ordenacao-tabela';
import { ExecutoresComponent,normalizarExecutores } from '@components/executores/executores.component';
﻿import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, OnDestroy, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatTimepickerModule } from '@angular/material/timepicker';
import { ActivatedRoute, Router } from '@angular/router';
import { ImagemManagerComponent } from '@components/imagem-manager/imagem-manager.component';
import { QuillModule } from 'ngx-quill';

import { AtendimentoService } from '@services/atendimento.service';
import { LoginService } from '@services/login.service';
import { ToastService } from '@services/toast.service';
import { UtilsService } from '@services/utils.service';
import { getHttpErrorMessage } from 'app/utils/http-error.util';
import { formatDateToTimeText, formatTimeOnBlur, formatTimeOnTyping } from 'app/utils/time-input.util';
import { CurrencyMaskModule } from 'ng2-currency-mask';

declare const bootstrap: any;

@Component({
  selector: 'app-cadastrar',
  imports: [CabecalhoOrdenavelComponent, ExecutoresComponent,CommonModule, FormsModule, ReactiveFormsModule, QuillModule, CurrencyMaskModule, ImagemManagerComponent, MatButtonModule, MatDatepickerModule, MatFormFieldModule, MatInputModule, MatSelectModule, MatTimepickerModule],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent implements AfterViewInit, OnDestroy {
  readonly ordenacaoTabela1 = new OrdenacaoTabela();

  private formBuilder = inject(FormBuilder);
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private atendimentoService = inject(AtendimentoService);
  private loginService = inject(LoginService);
  private utilsService = inject(UtilsService);
  private toastService = inject(ToastService);

  public executores = signal<any[]>([]);
  public listaExecutores = signal<any[]>([]);
  public mostrarOutro = signal(false);
  public outroNome = signal('');
  public readonly tipo_atendimento = TIPOS_ATENDIMENTO;
  public readonly statusAtendimento = [
    { id: 1, descricao: 'AGUARDANDO ATENDIMENTO' },
    { id: 5, descricao: 'AGENDADO' },
    { id: 2, descricao: 'EM ATENDIMENTO' },
    { id: 6, descricao: 'CONCLUÍDO' },
    { id: 3, descricao: 'FINALIZADO' },
    { id: 4, descricao: 'CANCELADO' }
  ];
  public inicioData: Date | null = null;
  public inicioHora: Date | null = null;
  public inicioHoraTexto = '';
  public fimData: Date | null = null;
  public fimHora: Date | null = null;
  public fimHoraTexto = '';
  public historicoObservacoes = '';

  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [''],
    id_empresa: ['', Validators.required],
    data_inicio: ['', Validators.required],
    data_fim: ['', Validators.required],
    solicitante: ['', Validators.required],
    tipo_atendimento: ['', Validators.required],
    status_atendimento: [1, Validators.required],
    executores: ['', Validators.required],
    descricao: ['', Validators.required],
    valor_servico: [null],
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

  public id_empresa: number | undefined;
  public id: number | null = null;
  private originalDataInicio = '';
  private originalDataFim = '';
  private movedModals: Array<{ element: HTMLElement; parent: ParentNode; nextSibling: Node | null }> = [];

  constructor() {
    const idEmpresaParam = this.activatedRoute.snapshot.queryParamMap.get('id_empresa');
    const idParam = this.activatedRoute.snapshot.queryParamMap.get('id');
    this.id_empresa = idEmpresaParam ? Number(idEmpresaParam) : undefined;
    this.id = idParam ? Number(idParam) : null;
    this.cadastroForm.controls['id_empresa'].patchValue(this.id_empresa);
    this.cadastroForm.controls['id'].patchValue(this.id);

    if (this.id !== null && this.id !== undefined) {
      this.carregarAtendimento();
    }

    this.consultarExecutores();
  }

  ngAfterViewInit(): void {
    this.moverModaisParaBody(['modalBusca', 'modalJustificativaData']);
  }

  ngOnDestroy(): void {
    this.restaurarModais();
  }

  public cadastrar() {
    this.sincronizarDatas();
    this.cadastroForm.controls['justificativa_alteracao_data'].patchValue('');
    this.atendimentoService.cadastrarAtendimento(this.cadastroForm).subscribe({
      next: (idCriado) => {
        this.id = Number(idCriado || 0) || null;
        this.cadastroForm.controls['id'].patchValue(this.id);
        this.toastService.success('Dados cadastrados com sucesso!');
        this.navegarAposSalvar();
      },
      error: err => {
        this.toastService.error(getHttpErrorMessage(err, 'Erro ao cadastrar o atendimento!'));
      }
    });
  }

  public atualizar() {
    this.sincronizarDatas();
    this.atendimentoService.atualizarAtendimento(this.cadastroForm).subscribe({
      next: () => {
        this.toastService.success('Dados atualizados com sucesso!');
        this.navegarAposSalvar();
      },
      error: err => {
        this.toastService.error(getHttpErrorMessage(err, 'Erro ao atualizar o atendimento!'));
      }
    });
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

  public setExecutor(item: any) {
    if (item?.id === 0) {
      const outro = this.listaExecutores().find(e => e.id === 0);
      if (outro) {
        this.outroNome.set(outro.nome);
      }
      this.mostrarOutro.set(true);
      return;
    }

    this.listaExecutores.update(lista => {
      const safeLista = Array.isArray(lista) ? lista : [];
      return safeLista.some(e => e.id === item.id) ? safeLista : [...safeLista, item];
    });

    this.atualizarExecutoresForm();
  }

  public confirmarOutro() {
    const nome = this.outroNome().trim();
    if (!nome) {
      return;
    }

    this.listaExecutores.update(lista => {
      const index = lista.findIndex(e => e.id === 0);
      if (index !== -1) {
        return lista.map(e => e.id === 0 ? { id: 0, nome } : e);
      }
      return [...lista, { id: 0, nome }];
    });

    this.outroNome.set('');
    this.mostrarOutro.set(false);
    this.atualizarExecutoresForm();
  }

  public removerExecutor(id: number) {
    this.listaExecutores.update(lista => lista.filter(item => item.id !== id));
    this.atualizarExecutoresForm();
  }

  private atualizarExecutoresForm() {
    this.cadastroForm.controls['executores'].patchValue(JSON.stringify(this.listaExecutores()));
  }

  public cadastrarAtualizarNovoAtendimento() {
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

    if (form.invalid) {
      this.toastService.warning(this.obterMensagemFormularioInvalido());
      window.scrollTo({ top: 0, behavior: 'smooth' });
      return false;
    }
    return true;
  }

  public carregarAtendimento() {
    this.atendimentoService.buscarPorId(this.id).subscribe({
      next: res => {
        this.cadastroForm.controls['id'].patchValue(res.id);
        this.cadastroForm.controls['id_empresa'].patchValue(res.id_empresa);
        this.id_empresa = res.id_empresa;
        this.definirDataHora('inicio', res.data_inicio);
        this.definirDataHora('fim', res.data_fim);
        this.cadastroForm.controls['solicitante'].patchValue(res.solicitante);
        this.cadastroForm.controls['executores'].patchValue(res.executores);
        this.cadastroForm.controls['descricao'].patchValue(res.descricao);
        this.cadastroForm.controls['valor_servico'].patchValue(res.valor_servico ?? null);
        this.historicoObservacoes = res.observacoes ?? '';
        this.cadastroForm.controls['observacoes'].patchValue('');
        this.cadastroForm.controls['justificativa_alteracao_data'].patchValue('');
        this.cadastroForm.controls['tipo_atendimento'].patchValue(res.tipo_atendimento);
        this.listaExecutores.set(normalizarExecutores(JSON.parse(res.executores || '[]')));
        this.sincronizarDatas();
        this.atualizarDatasOriginais();
      },
      error: err => console.log(err)
    });
  }

  public onInicioDataChange(value: unknown) {
    this.inicioData = this.parseDateOnlyValue(value);
    this.ajustarHoraFimSeNecessario();
    this.sincronizarDatas();
  }

  public onInicioHoraChange(value: Date | null) {
    this.inicioHora = value;
    this.ajustarHoraFimSeNecessario();
    this.sincronizarDatas();
  }

  public onFimDataChange(value: unknown) {
    this.fimData = this.parseDateOnlyValue(value);
    this.ajustarHoraFimSeNecessario();
    this.sincronizarDatas();
  }

  public onFimHoraChange(value: Date | null) {
    this.fimHora = value;
    this.ajustarHoraFimSeNecessario();
    this.sincronizarDatas();
  }

  public onInicioHoraPickerChange(value: Date | null): void {
    this.inicioHora = value;
    this.inicioHoraTexto = formatDateToTimeText(value);
    this.ajustarHoraFimSeNecessario();
    this.sincronizarDatas();
  }

  public onFimHoraPickerChange(value: Date | null): void {
    this.fimHora = value;
    this.fimHoraTexto = formatDateToTimeText(value);
    this.ajustarHoraFimSeNecessario();
    this.sincronizarDatas();
  }

  public onTimeInput(event: Event, campo: 'inicio' | 'fim'): void {
    this.aplicarDigitacaoHora(event, campo, false);
  }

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
    this.router.navigate([`/chamados/detalhes/${this.id}`], { queryParams: { id_empresa: this.id_empresa } });
  }

  private navegarAposSalvar() {
    this.fecharModalJustificativa();
    document.body.classList.remove('modal-open');
    document.querySelectorAll('.modal-backdrop').forEach(backdrop => backdrop.remove());
    this.redirecionar();
  }

  public limparFormulario() {
    if (this.id !== null && this.id !== undefined) {
      this.carregarAtendimento();
    } else {
      this.cadastroForm.reset();
      this.cadastroForm.controls['id_empresa'].patchValue(this.id_empresa);
      this.cadastroForm.controls['status_atendimento'].patchValue(1);
      this.cadastroForm.controls['observacoes'].patchValue('');
      this.cadastroForm.controls['justificativa_alteracao_data'].patchValue('');
      this.inicioData = null;
      this.inicioHora = null;
      this.inicioHoraTexto = '';
      this.fimData = null;
      this.fimHora = null;
      this.fimHoraTexto = '';
      this.cadastroForm.controls['valor_servico'].patchValue(null);
      this.historicoObservacoes = '';
      this.originalDataInicio = '';
      this.originalDataFim = '';
      this.listaExecutores.set([]);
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
    if (!value) {
      return null;
    }
    if (value instanceof Date) {
      return isNaN(value.getTime()) ? null : value;
    }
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
    if (this.cadastroForm.controls['solicitante'].invalid) {
      return 'Informe o solicitante.';
    }

    if (this.cadastroForm.controls['tipo_atendimento'].invalid) {
      return 'Selecione o tipo de atendimento.';
    }

    if (this.cadastroForm.controls['executores'].invalid) {
      return 'Selecione ao menos um executor.';
    }

    if (this.cadastroForm.controls['descricao'].invalid) {
      return 'Informe a descricao do atendimento.';
    }

    if (this.cadastroForm.hasError('intervaloInvalido')) {
      return 'A data/hora final nao pode ser menor que a inicial.';
    }

    return 'Revise os campos obrigatorios antes de salvar.';
  }
}
