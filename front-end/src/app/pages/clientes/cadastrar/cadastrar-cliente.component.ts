import { CodigoInternoPipe } from '@utils/codigo';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { AbstractControl, FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatRadioModule } from '@angular/material/radio';
import { NgxMaskDirective } from 'ngx-mask';
import { EmpresasService } from '@services/empresas.service';
import { ToastService } from '@services/toast.service';
import { UtilsService } from '@services/utils.service';
import { getHttpErrorMessage } from 'app/utils/http-error.util';
import { cpfCnpjValidator } from '@utils/cpf-cnpj-validator.util';

export interface DadosNovoCliente { nome: string; documento: string }
export interface ClienteCadastrado { documento: string; tipo: 'f' | 'j' }

@Component({
  selector: 'app-cadastrar-cliente',
  imports: [CodigoInternoPipe,
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    NgxMaskDirective,
    MatButtonModule,
    MatCardModule,
    MatCheckboxModule,
    MatDatepickerModule,
    MatFormFieldModule,
    MatInputModule,
    MatRadioModule
  ],
  templateUrl: './cadastrar-cliente.component.html',
  styleUrl: './cadastrar-cliente.component.css'
})
export class CadastrarClienteComponent {
  readonly modal = inject<MatDialogRef<CadastrarClienteComponent, ClienteCadastrado>>(MatDialogRef, { optional: true });
  private readonly dados = inject<DadosNovoCliente>(MAT_DIALOG_DATA, { optional: true });
  salvando = false;

  private formBuilder = inject(FormBuilder);
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private empresaService = inject(EmpresasService);
  private utilsService = inject(UtilsService);
  private toastService = inject(ToastService);

  public minDate = this.criarDataHoje();
  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [{ value: '', disabled: true }],
    tipo_pessoa: ['f', Validators.required],
    nome_fantasia: ['', Validators.required],
    razao_social: [''],
    cnpj: ['', [Validators.required, cpfCnpjValidator()]],
    inscricao: [''],
    contato: [''],
    possui_contrato: [false],
    data_inicio: [''],
    data_fim: [''],
    cep: [''],
    endereco: [''],
    numero: [null, Validators.min(0)],
    complemento: [''],
    bairro: [''],
    cidade: [''],
    uf: [''],
    telefone: [''],
    celular: ['', this.apenasNumerosMinLength(11)],
    email: ['']
  }, {
    validators: this.validarIntervaloDatas.bind(this)
  });

  public resposta = '';
  public id: number | null = null;
  private ultimoCnpjConsultado = '';

  constructor() {
    const idParam = this.modal ? null : this.activatedRoute.snapshot.paramMap.get('id');
    this.id = idParam ? Number(idParam) : null;
    if (this.modal && this.dados) {
      this.cadastroForm.patchValue({
        nome_fantasia: this.dados.nome,
        cnpj: this.dados.documento,
        tipo_pessoa: this.dados.documento.length > 11 ? 'j' : 'f'
      });
    }
    if (this.id && this.activatedRoute.snapshot.queryParamMap.get('tipo') !== 'f') {
      this.cadastroForm.controls['tipo_pessoa'].setValue('j');
    }
    this.atualizarValidadoresTipoPessoa();
    this.cadastroForm.get('data_inicio')?.valueChanges.subscribe(() => {
      this.cadastroForm.get('data_fim')?.updateValueAndValidity({ emitEvent: false });
    });

    if (this.id != null && this.id != undefined) {
      this.tipoPessoa === 'f' ? this.carregarClientePf() : this.carregarEmpresa();
    } else {
      this.atualizarValidadoresContrato();
    }
  }

  public get tipoPessoa(): 'f' | 'j' {
    return this.cadastroForm.controls['tipo_pessoa'].value === 'j' ? 'j' : 'f';
  }

  public aoAlterarTipoPessoa(tipo: 'f' | 'j'): void {
    if (this.id !== null) {
      return;
    }
    this.cadastroForm.controls['tipo_pessoa'].setValue(tipo, { emitEvent: false });
    if (tipo === 'f') {
      this.cadastroForm.controls['razao_social'].reset();
      this.aoAlterarContrato(false);
    }
    this.ultimoCnpjConsultado = '';
    this.atualizarValidadoresTipoPessoa();
  }

  public aoAlterarContrato(possuiContrato: boolean): void {
    this.cadastroForm.controls['possui_contrato'].setValue(possuiContrato, { emitEvent: false });
    if (!possuiContrato) {
      this.cadastroForm.controls['data_inicio'].reset();
      this.cadastroForm.controls['data_fim'].reset();
    }
    this.atualizarValidadoresContrato();
  }

  apenasNumerosMinLength(min: number) {
    return (control: any) => {
      const valor = control.value || '';
      const numeros = valor.replace(/\D/g, '');

      if (numeros.length === 0) {
        return null;
      }

      return numeros.length < min ? { minDigits: true } : null;
    };
  }

  public buscarCep() {
    const cep = this.cadastroForm.controls['cep'].value.replace(/\D/g, '');
    if (cep.length === 8) {
      this.utilsService.buscarEnderecoPorCep(cep).subscribe({
        next: (response) => {
          this.cadastroForm.controls['endereco'].patchValue(response.logradouro);
          this.cadastroForm.controls['numero'].patchValue(response.numero || null);
          this.cadastroForm.controls['complemento'].patchValue(response.complemento);
          this.cadastroForm.controls['bairro'].patchValue(response.bairro);
          this.cadastroForm.controls['cidade'].patchValue(response.localidade);
          this.cadastroForm.controls['uf'].patchValue(response.uf);
        },
        error: (error) => {
          console.log(error);
        }
      });
    }
  }

  public buscarCnpj() {
    if (this.tipoPessoa !== 'j') {
      return;
    }
    const cnpj = (this.cadastroForm.controls['cnpj'].value || '').replace(/\D/g, '');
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
        this.cadastroForm.controls['nome_fantasia'].patchValue(estabelecimento?.nome_fantasia ?? response?.razao_social ?? '');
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

  public imprimir() {
    Object.keys(this.cadastroForm.controls).forEach(key => {
      const control = this.cadastroForm.get(key);
      if (control?.invalid) {
        console.log('Campo invÃ¡lido:', key, control.errors);
      }
    });
  }

  public carregarEmpresa() {
    this.empresaService.buscarPorId(this.id).subscribe({
      next: (response) => {
        this.cadastroForm.controls['id'].patchValue(response.id);
        this.cadastroForm.controls['nome_fantasia'].patchValue(response.nome_fantasia);
        this.cadastroForm.controls['razao_social'].patchValue(response.razao_social);
        this.cadastroForm.controls['cnpj'].patchValue(response.cnpj);
        this.cadastroForm.controls['inscricao'].patchValue(response.inscricao);
        const possuiContrato = response.possui_contrato ?? Boolean(response.data_inicio || response.data_fim);
        this.cadastroForm.controls['possui_contrato'].patchValue(possuiContrato);
        this.cadastroForm.controls['data_inicio'].patchValue(response.data_inicio ? new Date(response.data_inicio) : null);
        this.cadastroForm.controls['data_fim'].patchValue(response.data_fim ? new Date(response.data_fim) : null);
        this.atualizarValidadoresContrato();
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
      },
      error: (error) => {
        console.log(error);
      }
    });
  }

  public validarDocumentoAoSair(): void {
    const control = this.cadastroForm.controls['cnpj'];
    control.markAsTouched();
    control.updateValueAndValidity();
    if (control.valid) this.buscarCnpj();
  }

  public carregarClientePf(): void {
    if (!this.id) {
      return;
    }
    this.empresaService.buscarClientePorId(this.id).subscribe({
      next: cliente => {
        this.cadastroForm.patchValue({
          id: cliente.id,
          tipo_pessoa: 'f',
          nome_fantasia: cliente.nome,
          razao_social: '',
          cnpj: cliente.documento,
          inscricao: '',
          contato: cliente.contato ?? '',
          possui_contrato: false,
          data_inicio: null,
          data_fim: null,
          cep: cliente.cep ?? '',
          endereco: cliente.endereco ?? '',
          numero: cliente.numero ?? null,
          complemento: cliente.complemento ?? '',
          bairro: cliente.bairro ?? '',
          cidade: cliente.cidade ?? '',
          uf: cliente.uf ?? '',
          telefone: cliente.telefone ?? '',
          celular: cliente.celular ?? '',
          email: cliente.email ?? ''
        });
        this.atualizarValidadoresTipoPessoa();
        this.atualizarValidadoresContrato();
      },
      error: error => this.toastService.error(getHttpErrorMessage(error, 'Erro ao carregar o cliente.'))
    });
  }

  public verificarDatas() {
    if (!this.cadastroForm.controls['possui_contrato'].value) {
      this.cadastroForm.controls['data_inicio'].setValue(null);
      this.cadastroForm.controls['data_fim'].setValue(null);
      return;
    }

    const dataInicio = this.cadastroForm.controls['data_inicio'].value;
    if (dataInicio instanceof Date) {
      this.cadastroForm.controls['data_inicio'].patchValue(this.formatarDataSemHora(dataInicio));
    }

    const dataFim = this.cadastroForm.controls['data_fim'].value;
    if (dataFim instanceof Date) {
      this.cadastroForm.controls['data_fim'].patchValue(this.formatarDataSemHora(dataFim));
    }
  }

  verificarFormularioValido() {
    const form = this.cadastroForm;
    Object.keys(form.controls).forEach(campo => {
      const control = form.get(campo);
      control?.markAsTouched();
      control?.updateValueAndValidity();
    });

    if (form.invalid) {
      window.scrollTo({ top: 0, behavior: 'smooth' });
      return false;
    }

    return true;
  }

  public cadastrarAtualizarEmpresa() {
    if (this.salvando) return;
    if (this.verificarFormularioValido()) {
      for (const campo of ['nome_fantasia', 'razao_social']) {
        const controle = this.cadastroForm.controls[campo];
        if (controle.value) controle.setValue(controle.value.toUpperCase());
      }
      if (this.modal) {
        this.salvando = true;
        this.modal.disableClose = true;
        this.cadastroForm.disable();
      }
      this.verificarDatas();
      if (this.tipoPessoa === 'f') {
        this.salvarClientePf();
        return;
      }
      this.id !== null && this.id !== undefined
        ? this.empresaService.atualizarEmpresa(this.cadastroForm).subscribe({
          next: () => {
            this.toastService.success('Dados atualizados com sucesso!');
            this.redirecionar();
          },
          error: (error) => {
            this.toastService.error(getHttpErrorMessage(error, 'Erro ao atualizar a empresa!'));
          }
        })
        : this.empresaService.cadastrarEmpresa(this.cadastroForm).subscribe({
          next: () => {
            this.toastService.success('Dados cadastrados com sucesso!');
            this.redirecionar();
          },
          error: (error) => {
            this.falhaCadastro(error, 'Erro ao cadastrar a empresa!');
          }
        });
    }
  }

  public limparFormulario() {
    if (this.id !== null && this.id !== undefined) {
      this.tipoPessoa === 'f' ? this.carregarClientePf() : this.carregarEmpresa();
    } else {
      this.cadastroForm.reset({ tipo_pessoa: 'f', possui_contrato: false });
      this.atualizarValidadoresTipoPessoa();
      this.atualizarValidadoresContrato();
    }
  }

  private falhaCadastro(erro: unknown, mensagem: string): void {
    if (this.modal) {
      this.salvando = false;
      this.modal.disableClose = false;
      this.cadastroForm.enable();
      this.cadastroForm.controls['id'].disable();
      this.atualizarValidadoresContrato();
    }
    this.toastService.error(getHttpErrorMessage(erro, mensagem));
  }

  public redirecionar() {
    if (this.modal) {
      const documento = String(this.cadastroForm.getRawValue().cnpj).replace(/\D/g, '');
      this.modal.close({ documento, tipo: this.tipoPessoa });
      return;
    }
    this.router.navigate(['/clientes/listar']);
  }

  public isInvalid(controlName: string): boolean {
    const control = this.cadastroForm.get(controlName);
    return !!control && control.touched && control.invalid;
  }

  public hasDateRangeError(controlName: 'data_inicio' | 'data_fim'): boolean {
    const control = this.cadastroForm.get(controlName);
    return !!control && (control.touched || control.dirty) && (
      control.hasError('dataFinalMenorQueDataInicial') ||
      this.cadastroForm.hasError('dataInicioMaiorQueDataFim')
    );
  }

  private formatarDataSemHora(data: Date): string {
    const dataNormalizada = new Date(data);
    dataNormalizada.setHours(0, 0, 0, 0);
    return this.utilsService.formatarDatas(dataNormalizada);
  }

  private dataNaoPodeSerPassadaValidator(control: AbstractControl): ValidationErrors | null {
    if (!control.value || !(control.value instanceof Date)) {
      return null;
    }

    const data = new Date(control.value);
    data.setHours(0, 0, 0, 0);

    return data < this.minDate ? { dataPassada: true } : null;
  }

  private dataFinalMaiorOuIgualInicialValidator(control: AbstractControl): ValidationErrors | null {
    if (!control.value || !(control.value instanceof Date) || !control.parent) {
      return null;
    }

    const dataInicio = control.parent.get('data_inicio')?.value;
    if (!(dataInicio instanceof Date)) {
      return null;
    }

    const inicio = new Date(dataInicio);
    const fim = new Date(control.value);
    inicio.setHours(0, 0, 0, 0);
    fim.setHours(0, 0, 0, 0);

    return fim < inicio ? { dataFinalMenorQueDataInicial: true } : null;
  }

  private validarIntervaloDatas(group: AbstractControl): ValidationErrors | null {
    if (!group.get('possui_contrato')?.value) {
      return null;
    }

    const dataInicio = group.get('data_inicio')?.value;
    const dataFim = group.get('data_fim')?.value;

    if (!(dataInicio instanceof Date) || !(dataFim instanceof Date)) {
      return null;
    }

    const inicio = new Date(dataInicio);
    const fim = new Date(dataFim);
    inicio.setHours(0, 0, 0, 0);
    fim.setHours(0, 0, 0, 0);

    return inicio > fim ? { dataInicioMaiorQueDataFim: true } : null;
  }

  private criarDataHoje(): Date {
    const hoje = new Date();
    hoje.setHours(0, 0, 0, 0);
    return hoje;
  }

  private atualizarValidadoresContrato(): void {
    const possuiContrato = this.tipoPessoa === 'j' && Boolean(this.cadastroForm.controls['possui_contrato'].value);
    const dataInicio = this.cadastroForm.controls['data_inicio'];
    const dataFim = this.cadastroForm.controls['data_fim'];

    dataInicio.setValidators(possuiContrato ? [Validators.required] : []);
    dataFim.setValidators(possuiContrato
      ? [Validators.required, this.dataNaoPodeSerPassadaValidator.bind(this), this.dataFinalMaiorOuIgualInicialValidator.bind(this)]
      : []);

    dataInicio.updateValueAndValidity({ emitEvent: false });
    dataFim.updateValueAndValidity({ emitEvent: false });
    this.cadastroForm.updateValueAndValidity({ emitEvent: false });
  }

  private atualizarValidadoresTipoPessoa(): void {
    const razaoSocial = this.cadastroForm.controls['razao_social'];
    razaoSocial.setValidators(this.tipoPessoa === 'j' ? [Validators.required] : []);
    razaoSocial.updateValueAndValidity({ emitEvent: false });
    this.cadastroForm.controls['cnpj'].updateValueAndValidity({ emitEvent: false });
  }

  private salvarClientePf(): void {
    const valor = this.cadastroForm.getRawValue();
    const cliente = {
      nome: valor.nome_fantasia,
      documento: valor.cnpj,
      cep: valor.cep,
      endereco: valor.endereco,
      numero: valor.numero,
      complemento: valor.complemento,
      bairro: valor.bairro,
      cidade: valor.cidade,
      uf: valor.uf,
      telefone: valor.telefone,
      celular: valor.celular,
      email: valor.email,
      contato: valor.contato
    };
    const operacao = this.id
      ? this.empresaService.atualizarCliente(this.id, cliente)
      : this.empresaService.cadastrarCliente(cliente);
    operacao.subscribe({
      next: () => {
        this.toastService.success(this.id ? 'Cliente atualizado com sucesso!' : 'Cliente cadastrado com sucesso!');
        this.redirecionar();
      },
      error: error => this.falhaCadastro(error, 'Erro ao salvar o cliente!')
    });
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
}


