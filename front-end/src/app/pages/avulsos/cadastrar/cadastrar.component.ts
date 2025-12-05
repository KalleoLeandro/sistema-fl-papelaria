import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AvulsoService } from '@services/avulso.service';
import { LoginService } from '@services/login.service';
import { UtilsService } from '@services/utils.service';
import { FlatpickrModule } from 'angularx-flatpickr';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { NgxMaskDirective } from 'ngx-mask';
import { QuillModule } from 'ngx-quill';

@Component({
  selector: 'app-cadastrar',
  imports: [CommonModule, FormsModule, ReactiveFormsModule, NgxMaskDirective, CurrencyMaskModule, FlatpickrModule, QuillModule],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent {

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
  public nomeExecutor: string = "";
  public listaExecutores = signal<any[]>([]);
  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [{ value: '', disabled: true }],
    nome_cliente: ['', Validators.required],
    tipo_pessoa: ['', Validators.required],
    cpf_cnpj: ['', Validators.required],
    ie: [''],
    contato: [''],
    tipo_atendimento: [''],
    data_inicio: ['', Validators.required],
    data_fim: ['', Validators.required],
    id_executor: [null, Validators.required],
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
    celular: [''],
    email: ['']
  });

  public consultaForm: FormGroup = this.formBuilder.group({
    nome: ['', Validators.required]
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


  onChangePreco(event: any) {
    const field = event.target.name;
    const control = this.cadastroForm.get(field);
    const value = control?.value ?? 0;

    if (value <= this.MAX_VALUE) {
      this.lastValidValues[field] = value;
    } else {
      control?.setValue(this.lastValidValues[field]);
    }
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
    this.loginService.buscarPorNome(this.consultaForm.controls['nome'].value, this.token).subscribe({
      next: (response) => {
        this.listaExecutores.set(response);
      },
      error: (error) => {
        console.log(error)
      }
    })
  }

   public setExecutor(id: number, nome: string) {
    this.cadastroForm.controls['id_executor'].patchValue(id);
    this.nomeExecutor = nome;
    document.getElementById("close-modal-escolha")?.click();
  }

  public carregarAtendimentoAvulso() {
    this.avulsoService.buscarPorId(this.id, this.token).subscribe({
      next: (response) => {
        console.log(response);
        this.cadastroForm.controls['id'].patchValue(response.id);
        this.cadastroForm.controls['nome_cliente'].patchValue(response.nome_cliente);
        this.cadastroForm.controls['tipo_pessoa'].patchValue(response.tipo_pessoa);
        this.cadastroForm.controls['cpf_cnpj'].patchValue(response.cpf_cnpj);
        this.cadastroForm.controls['ie'].patchValue(response.ie);
        this.cadastroForm.controls['data_inicio'].patchValue(new Date(response.data_inicio));
        this.cadastroForm.controls['data_fim'].patchValue(new Date(response.data_fim));        
        this.cadastroForm.controls['descricao'].patchValue(response.descricao);
        this.cadastroForm.controls['valor_servico'].patchValue(response.valor_servico);
        this.cadastroForm.controls['tipo_atendimento'].patchValue(response.tipo_atendimento);
        this.cadastroForm.controls['id_executor'].patchValue(response.id_executor);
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
        this.nomeExecutor = response.executor;
        console.log(this.getInvalidControls(this.cadastroForm));
        
      },
      error: (error) => {
        console.log(error);
      }
    })
  }

  getInvalidControls(form: FormGroup): string[] {
  const invalid = [];
  const controls = form.controls;

  for (const name in controls) {
    if (controls[name].invalid) {
      invalid.push(name);
    }
  }

  return invalid;
}

  public cadastrarAtualizarAvulso() {
    this.id !== null && this.id !== undefined ?
      this.atualizar() : this.cadastrar();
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
