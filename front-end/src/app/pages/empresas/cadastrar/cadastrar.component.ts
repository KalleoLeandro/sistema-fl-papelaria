import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormsModule, ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { EmpresasService } from '@services/empresas.service';
import { UtilsService } from '@services/utils.service';
import { FlatpickrModule } from 'angularx-flatpickr';
import { NgxMaskDirective } from 'ngx-mask';

@Component({
  selector: 'app-cadastrar',
  imports: [CommonModule, FormsModule, ReactiveFormsModule, NgxMaskDirective, FlatpickrModule],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent {

  private formBuilder = inject(FormBuilder);
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private empresaService = inject(EmpresasService);
  private utilsService = inject(UtilsService);
  private token: string = sessionStorage.getItem('token') || '';

  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [{ value: '', disabled: true }],
    nome_fantasia: ['', Validators.required],
    razao_social: ['', Validators.required],
    cnpj: [''],
    inscricao: [''],
    contato: [''],
    data_inicio: ['', Validators.required],
    data_fim: ['', Validators.required],
    cep: [''],
    endereco: [{ value: '', disabled: true }],
    numero: [null, Validators.min(0)],
    complemento: [''],
    bairro: [{ value: '', disabled: true }],
    cidade: [{ value: '', disabled: true }],
    uf: [{ value: '', disabled: true }],
    telefone: [''],
    celular: ['', this.apenasNumerosMinLength(11)],
    email: ['']
  });

  public resposta: string = "";
  public id: number | null = null;



  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    if (this.id != null && this.id != undefined) {
      this.carregarEmpresa();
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
      })
    }
  }

  public imprimir() {
    Object.keys(this.cadastroForm.controls).forEach(key => {
      const control = this.cadastroForm.get(key);
      if (control?.invalid) {
        console.log('Campo inválido:', key, control.errors);
      }
    });
  }

  public carregarEmpresa() {
    this.empresaService.buscarPorId(this.id, this.token).subscribe({
      next: (response) => {
        this.cadastroForm.controls['id'].patchValue(response.id);
        this.cadastroForm.controls['nome_fantasia'].patchValue(response.nome_fantasia);
        this.cadastroForm.controls['razao_social'].patchValue(response.razao_social);
        this.cadastroForm.controls['cnpj'].patchValue(response.cnpj);
        this.cadastroForm.controls['inscricao'].patchValue(response.inscricao);
        this.cadastroForm.controls['data_inicio'].patchValue(new Date(response.data_inicio));
        this.cadastroForm.controls['data_fim'].patchValue(new Date(response.data_fim));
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
    })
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
    if (this.verificarFormularioValido()) {
      this.verificarDatas();
      this.id !== null && this.id !== undefined ?
        this.empresaService.atualizarEmpresa(this.cadastroForm, this.token).subscribe({
          next: (res) => {
            this.id != null && this.id != undefined ? this.resposta = "Dados atualizados com sucesso!" : this.resposta = "Dados cadastrados com sucesso!";
            document.getElementById("botaoModal")?.click();
          },
          error: (err) => {
            this.id != null && this.id != undefined ? this.resposta = "Erro ao atualizar o usuário!" : this.resposta = "Erro ao cadastrar o usuário!";
            document.getElementById("botaoModal")?.click();
          }
        })

        :

        this.empresaService.cadastrarEmpresa(this.cadastroForm, this.token).subscribe({
          next: (res) => {
            this.resposta = "Dados cadastrados com sucesso!";
            document.getElementById("botaoModal")?.click();
            this.limparFormulario();
          },
          error: (err) => {
            this.resposta = "Erro ao cadastrar a empresa!";
            document.getElementById("botaoModal")?.click();
          }
        })
    }
  }

  public limparFormulario() {
    if (this.id !== null && this.id !== undefined) {
      this.carregarEmpresa();
    } else {
      this.cadastroForm.reset();
    }
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro")) {
      this.router.navigate([`/empresas/listar`]);
    }
  }

}
