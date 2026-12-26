import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Fornecedor } from '@models/fornecedor';
import { FornecedorService } from '@services/fornecedor.service';
import { ToastService } from '@services/toast.service';
import { UtilsService } from '@services/utils.service';
import { getHttpErrorMessage } from '@utils/http-error.util';
import { documentoFornecedorValido } from '@utils/documento-fornecedor.util';
@Component({ selector:'app-cadastrar-fornecedor', standalone:true,
  imports:[CommonModule,ReactiveFormsModule,RouterLink,MatButtonModule,MatFormFieldModule,MatInputModule,MatSelectModule],
  templateUrl:'./cadastrar-fornecedor.component.html', styleUrl:'./cadastrar-fornecedor.component.css' })
export class CadastrarFornecedorComponent {
  private fb = inject(FormBuilder);
  private service = inject(FornecedorService);
  private toast = inject(ToastService);
  private utils = inject(UtilsService);
  private router = inject(Router);
  /** Presente quando o cadastro é aberto em janela por outro formulário. */
  readonly janela = inject<MatDialogRef<CadastrarFornecedorComponent, Fornecedor>>(MatDialogRef, { optional: true });
  private route = inject(ActivatedRoute);
  id = Number(this.route.snapshot.paramMap.get('id')) || undefined;
  readonly = this.route.snapshot.data['readonly'] === true;
  podeEditar = ['ADMIN','DEV','COMERCIAL'].includes(sessionStorage.getItem('perfil') || 'USER');
  salvando = false;
  consultandoCnpj = false;
  private ultimoCnpjConsultado = '';
  private consultaCnpj = 0;
  carregando = !!this.id;
  erroCarga = false;
  ufs = ['AC','AL','AP','AM','BA','CE','DF','ES','GO','MA','MT','MS','MG','PA','PB','PR','PE','PI','RJ','RN','RS','RO','RR','SC','SP','SE','TO','EX'];
  criadoEm?: string;
  atualizadoEm?: string;
  form = this.fb.group({
    tipo_pessoa: ['j', Validators.required],
    documento: ['', [Validators.maxLength(18)]],
    razao_social: ['', [Validators.required, Validators.maxLength(120)]],
    nome_fantasia: ['', [Validators.maxLength(120)]],
    inscricao_estadual: ['', [Validators.maxLength(14)]],
    inscricao_municipal: ['', [Validators.maxLength(15)]],
    cep: ['', [Validators.maxLength(8), Validators.pattern(/^[0-9]{8}$/)]],
    endereco: ['', [Validators.maxLength(120)]],
    numero: ['', [Validators.maxLength(60)]],
    complemento: ['', [Validators.maxLength(120)]],
    bairro: ['', [Validators.maxLength(60)]],
    cidade: ['', [Validators.maxLength(60)]],
    uf: ['', [Validators.maxLength(2)]],
    telefone: ['', [Validators.maxLength(20)]],
    celular: ['', [Validators.maxLength(20)]],
    email: ['', [Validators.maxLength(254), Validators.email]],
    contato: ['', [Validators.maxLength(120)]],
  }, { validators: group => !String(group.get('documento')?.value ?? '').trim() || documentoFornecedorValido(group.get('documento')?.value, group.get('tipo_pessoa')?.value) ? null : { documentoInvalido: true } });
  constructor() {
    if (this.readonly) this.form.disable();
    if (this.id) this.carregar();
  }
  carregar(): void {
    if (!this.id) return;
    this.carregando = true;
    this.service.buscar(this.id).subscribe({
      next: dados => { this.form.patchValue(dados); this.criadoEm = dados.criado_em; this.atualizadoEm = dados.atualizado_em; this.carregando = false; this.erroCarga = false; },
      error: erro => { this.carregando = false; this.erroCarga = true; this.toast.error(getHttpErrorMessage(erro,'Erro ao carregar fornecedor.')); }
    });
  }
  buscarCnpj(): void {
    this.form.controls.documento.markAsTouched();
    const cnpj = String(this.form.controls.documento.value || '').toUpperCase().replace(/[. /-]/g, '');
    if (this.readonly || this.salvando || this.form.controls.tipo_pessoa.value !== 'j' ||
        !/^[0-9]{14}$/.test(cnpj) || !documentoFornecedorValido(cnpj, 'j') || cnpj === this.ultimoCnpjConsultado) return;
    this.ultimoCnpjConsultado = cnpj;
    const consulta = ++this.consultaCnpj;
    this.consultandoCnpj = true;
    this.utils.buscarDadosPorCnpj(cnpj).subscribe({
      next: dados => {
        if (consulta !== this.consultaCnpj) return;
        this.consultandoCnpj = false;
        const atual = String(this.form.controls.documento.value || '').toUpperCase().replace(/[. /-]/g, '');
        if (atual !== cnpj || this.form.controls.tipo_pessoa.value !== 'j' || this.readonly) return;
        const estabelecimento = dados?.estabelecimento;
        if (!estabelecimento) { this.ultimoCnpjConsultado = ''; this.toast.warning('CNPJ nao encontrado. Preencha os dados manualmente.'); return; }
        const uf = estabelecimento.estado?.sigla || '';
        const inscricao = (estabelecimento.inscricoes_estaduais || []).find((item: any) => item.ativo && item.estado?.sigla === uf);
        this.form.patchValue({
          razao_social: dados.razao_social || '',
          nome_fantasia: estabelecimento.nome_fantasia || dados.razao_social || '',
          cep: String(estabelecimento.cep || '').replace(/\D/g, ''),
          endereco: [estabelecimento.tipo_logradouro, estabelecimento.logradouro].filter(Boolean).join(' '),
          numero: String(estabelecimento.numero || ''),
          complemento: estabelecimento.complemento || '',
          bairro: estabelecimento.bairro || '',
          cidade: estabelecimento.cidade?.nome || '',
          uf,
          telefone: [estabelecimento.ddd1, estabelecimento.telefone1].filter(Boolean).join(''),
          email: estabelecimento.email || ''
        });
        if (inscricao?.inscricao_estadual) this.form.controls.inscricao_estadual.setValue(inscricao.inscricao_estadual);
      },
      error: () => {
        if (consulta !== this.consultaCnpj) return;
        this.consultandoCnpj = false;
        this.ultimoCnpjConsultado = '';
        this.toast.warning('Nao foi possivel consultar o CNPJ. Preencha os dados manualmente ou tente novamente.');
      }
    });
  }
  buscarCep(): void {
    const cep = this.form.controls.cep.value || '';
    if (this.readonly || !/^[0-9]{8}$/.test(cep)) return;
    this.utils.buscarEnderecoPorCep(cep).subscribe({ next: endereco => {
      if (endereco.erro) { this.toast.warning('CEP nao encontrado.'); return; }
      this.form.patchValue({endereco:endereco.logradouro,bairro:endereco.bairro,cidade:endereco.localidade,uf:endereco.uf});
    }, error: () => this.toast.warning('Nao foi possivel consultar o CEP. Preencha o endereco manualmente.') });
  }
  salvar(): void {
    if (this.readonly || this.salvando || this.consultandoCnpj || this.carregando || this.erroCarga) return;
    this.form.markAllAsTouched();
    if (this.form.invalid) { this.toast.warning('Confira os campos obrigatorios e o CPF/CNPJ informado.'); return; }
    this.salvando = true;
    const fornecedor = this.form.getRawValue() as Fornecedor;
    this.service.salvar(fornecedor,this.id).subscribe({
      next: () => { this.salvando = false; this.toast.success('Fornecedor salvo com sucesso.'); if (this.janela) { this.janela.close(fornecedor); return; } this.router.navigate(['/fornecedores/listar']); },
      error: erro => { this.salvando = false; this.toast.error(getHttpErrorMessage(erro,'Erro ao salvar fornecedor.')); }
    });
  }
}
