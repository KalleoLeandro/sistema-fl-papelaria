import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AvulsoService } from '@services/avulso.service';
import { LoginService } from '@services/login.service';
import { UtilsService } from '@services/utils.service';
import { FlatpickrModule } from 'angularx-flatpickr';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { NgxMaskDirective } from 'ngx-mask';
import { QuillModule } from 'ngx-quill';
import { merge } from 'rxjs';

@Component({
  selector: 'app-cadastrar',
  imports: [CommonModule, FormsModule, ReactiveFormsModule, NgxMaskDirective, CurrencyMaskModule, FlatpickrModule, QuillModule],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent implements OnInit {

  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private utilsService = inject(UtilsService);
  private avulsoService = inject(AvulsoService);
  private loginService = inject(LoginService);
  public resposta: string = "";
  private token: string = sessionStorage.getItem('token') || '';
  public id: number | null = null;
  private formBuilder = inject(FormBuilder);
  public tipo_atendimento: string[] = ['Remoto', 'Presencial'];
  public executores = signal<any[]>([]);
  public listaExecutores = signal<any[]>([]);
  public mostrarOutro = signal(false);
  public outroNome = signal('');
  public deslocamento: number = 0;
  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [{ value: '', disabled: true }],
    nome_cliente: ['', Validators.required],
    tipo_pessoa: ['f', Validators.required],
    cpf_cnpj: ['', Validators.required],
    ie: [''],
    razao_social: [''],
    contato: [''],
    tipo_atendimento: [''],
    data_inicio: ['', Validators.required],
    data_fim: ['', Validators.required],
    executores: ['', Validators.required],
    descricao: ['', Validators.required],
    valor_servico: [null, Validators.required],
    cep: [''],
    endereco: [{ value: '', disabled: true }],
    numero: [null, Validators.min(0)],
    complemento: [''],
    bairro: [{ value: '', disabled: true }],
    cidade: [{ value: '', disabled: true }],
    uf: [{ value: '', disabled: true }],
    telefone: [''],
    celular: ['', this.apenasNumerosMinLength(11)],
    email: [''],
    deslocamento: [null],
    valor_deslocamento: [null],
    total: [null]
  });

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

  readonly MAX_VALUE = 10000;

  private lastValidValues: Record<string, number> = {
    valor_servico: 0,
  };

  constructor() {
    this.id = this.activatedRoute.snapshot.queryParamMap.get('id') as unknown as number;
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


  public verificarDatas() {
    const dataInicio = this.cadastroForm.controls['data_inicio'].value;
    if (dataInicio instanceof Date) {
      this.cadastroForm.controls['data_inicio'].patchValue(this.utilsService.formatarDatas(dataInicio));
    }
    const dataFim = this.cadastroForm.controls['data_fim'].value;
    if (dataFim instanceof Date) {
      this.cadastroForm.controls['data_fim'].patchValue(this.utilsService.formatarDatas(dataFim));
    }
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
    
    const valorKmCentavos =
      Number(this.cadastroForm.get('valor_deslocamento')?.value) || 0;

    const valorKm = valorKmCentavos;

    const total = km * valorKm;

    this.cadastroForm.get('total')?.setValue(total, {
      emitEvent: false
    });
  }



  private parseCurrency(value: any): number {
    if (!value) return 0;

    return Number(
      value
        .toString()
        .replace('R$', '')
        .replace(/\./g, '')
        .replace(',', '.')
        .trim()
    );
  }

  onTipoPessoaChange(tipo: 'f' | 'j'): void {
    const form = this.cadastroForm;

    const cpfCnpj = form.get('cpf_cnpj');
    const razao = form.get('razao_social');
    const ie = form.get('ie');

    cpfCnpj?.setValidators([Validators.required]);
    cpfCnpj?.setValue('');

    razao?.clearValidators();
    if (tipo === 'j') {
      razao?.setValidators([Validators.required]);
    } else {
      razao?.setValue(null);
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
        next: (response) => {
          this.cadastroForm.controls['endereco'].patchValue(response.logradouro);
          this.cadastroForm.controls['bairro'].patchValue(response.bairro);
          this.cadastroForm.controls['cidade'].patchValue(response.localidade);
          this.cadastroForm.controls['uf'].patchValue(response.uf);
        },
        error: (error) => {
          console.log(error);
        }
      })
    }
  }

  public consultarExecutores() {
    this.loginService.buscarTodos(this.token).subscribe({
      next: (response) => {
        this.executores.set(response);
      },
      error: (error) => {
        console.log(error);
      }
    })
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

      const exists = safeLista.some(e => e.id === item.id);
      if (exists) return safeLista;

      return [...safeLista, item];
    });

    this.atualizarExecutoresForm();
  }




  public confirmarOutro() {
    const nome = this.outroNome().trim();
    if (!nome) return;

    this.listaExecutores.update(lista => {
      const index = lista.findIndex(e => e.id === 0);

      if (index !== -1) {
        return lista.map(e =>
          e.id === 0 ? { id: 0, nome } : e
        );
      }

      return [...lista, { id: 0, nome }];
    });

    this.outroNome.set('');
    this.mostrarOutro.set(false);

    this.atualizarExecutoresForm();
  }


  public removerExecutor(id: number) {
    this.listaExecutores.update(lista =>
      lista.filter(item => item.id !== id)
    );
  }

  private atualizarExecutoresForm() {
    const executoresString = JSON.stringify(this.listaExecutores());
    this.cadastroForm.controls['executores'].patchValue(executoresString);
  }





  public carregarAtendimentoAvulso() {
    this.avulsoService.buscarPorId(this.id, this.token).subscribe({
      next: (response) => {
        this.cadastroForm.controls['id'].patchValue(response.id);
        this.cadastroForm.controls['nome_cliente'].patchValue(response.nome_cliente);
        this.cadastroForm.controls['razao_social'].patchValue(response.razao_social);
        this.cadastroForm.controls['tipo_pessoa'].patchValue(response.tipo_pessoa);
        this.cadastroForm.controls['cpf_cnpj'].patchValue(response.cpf_cnpj);
        this.cadastroForm.controls['ie'].patchValue(response.ie);
        this.cadastroForm.controls['data_inicio'].patchValue(new Date(response.data_inicio));
        this.cadastroForm.controls['data_fim'].patchValue(new Date(response.data_fim));
        this.cadastroForm.controls['descricao'].patchValue(response.descricao);
        this.cadastroForm.controls['valor_servico'].patchValue(response.valor_servico);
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
        this.cadastroForm.controls['deslocamento']
          .patchValue(response.deslocamento, { emitEvent: false });

        this.cadastroForm.controls['valor_deslocamento']
          .patchValue(response.valor_deslocamento, { emitEvent: false });

        this.cadastroForm.controls['total']
          .patchValue(response.total, { emitEvent: false });
        this.listaExecutores.set(JSON.parse(response.executores));
      },
      error: (error) => {
        console.log(error);
      }
    })
  }


  public cadastrarAtualizarAvulso() {
    if (this.verificarFormularioValido()) {
      this.id !== null && this.id !== undefined ?
        this.atualizar() : this.cadastrar();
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

  getInvalidControls(form: FormGroup): string[] {
    return Object.keys(form.controls).filter(campo => form.get(campo)?.invalid);
  }

  public cadastrar() {
    this.avulsoService.cadastrarAvulso(this.cadastroForm, this.token).subscribe({
      next: (res) => {
        this.resposta = "Dados cadastrados com sucesso!";
        document.getElementById("botaoModal")?.click();
      },
      error: (err) => {
        this.resposta = "Erro ao cadastrar o atendimento avulso!";
        document.getElementById("botaoModal")?.click();
      }
    })
  }

  public atualizar() {
    this.verificarDatas();
    this.avulsoService.atualizarAvulso(this.cadastroForm, this.token).subscribe({
      next: (res) => {
        this.resposta = "Dados atualizados com sucesso!";
        document.getElementById("botaoModal")?.click();
      },
      error: (err) => {
        this.resposta = "Erro ao atualizar o atendimento avulso!";
        document.getElementById("botaoModal")?.click();
      }
    })
  }

  public selecionar() {
    this.cadastroForm.controls['cpf_cnpj'].patchValue('');
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro")) {
      this.router.navigate(['/avulsos/listar'])
    }
  }

  public limparFormulario() {
    if (this.id !== null && this.id !== undefined) {
      this.carregarAtendimentoAvulso();
    } else {
      this.cadastroForm.reset();
    }
  }
}

