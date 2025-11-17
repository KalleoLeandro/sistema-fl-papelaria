import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormsModule, ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { EmpresasService } from '@services/empresas.service';
import { NgxMaskDirective } from 'ngx-mask';

@Component({
  selector: 'app-cadastrar',
  imports: [CommonModule, FormsModule, ReactiveFormsModule, NgxMaskDirective],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent {

  private formBuilder = inject(FormBuilder);
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private empresaService = inject(EmpresasService);
  private token: string = sessionStorage.getItem('token') || '';

  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [{ value: '', disabled: true }],
    nome: ['', Validators.required],
    cnpj: [''],
    inscricao: ['']
  });

  public resposta: string = "";
  public id: number | null = null;



  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    if (this.id != null && this.id != undefined) {
      this.carregarEmpresa();
    }
  }

  public carregarEmpresa() {
    this.empresaService.buscarPorId(this.id, this.token).subscribe({
      next: (response) => {
        this.cadastroForm.controls['id'].patchValue(response.id);
        this.cadastroForm.controls['nome'].patchValue(response.nome);
        this.cadastroForm.controls['cnpj'].patchValue(response.cnpj);
        this.cadastroForm.controls['inscricao'].patchValue(response.inscricao);
      },
      error: (error) => {
        console.log(error);
      }
    })
  }


  public cadastrarAtualizarEmpresa() {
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

  public limparFormulario() {
    if (this.id !== null && this.id !== undefined) {
      this.carregarEmpresa();
    } else {
      this.cadastroForm.reset();
    }
  }

  public redirecionar() {
    this.router.navigate([`/empresas/listar`]);
  }

}
