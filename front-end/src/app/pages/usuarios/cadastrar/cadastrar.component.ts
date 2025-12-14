import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { TiposLogin } from '@models/tipoLogin';
import { LoginService } from '@services/login.service';
import { UtilsService } from '@services/utils.service';
import { NgxMaskDirective } from 'ngx-mask';

@Component({
  selector: 'app-cadastrar',
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent {
  private formBuilder = inject(FormBuilder);
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private utilsService = inject(UtilsService);
  private loginService = inject(LoginService);
  private token: string = sessionStorage.getItem('token') || '';

  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [{ value: '', disabled: true }],
    nome: ['', Validators.required],
    login: ['', Validators.required],
    senha: ['', Validators.required],
    perfil: ['', Validators.required]
  });

  public perfil: Array<string> = TiposLogin;
  public resposta: string = "";
  public id: number | null = null;

  constructor() {
    this.id = this.activatedRoute.snapshot.queryParamMap.get('id') as unknown as number;
    if (this.id != null && this.id != undefined) {
      this.carregarUsuario();
    }
  }


  public carregarUsuario() {
    this.loginService.buscarPorId(this.id, this.token).subscribe({
      next: (response) => {
        this.cadastroForm.controls['id'].patchValue(response.id);
        this.cadastroForm.controls['nome'].patchValue(response.nome);
        this.cadastroForm.controls['login'].patchValue(response.login);
        this.cadastroForm.controls['senha'].patchValue(response.senha);
        this.cadastroForm.controls['perfil'].patchValue(response.perfil);
      },
      error: (error) => {
        console.log(error);
      }
    })
  }

  public cadastrarAtualizarUsuario() {
    this.id !== null && this.id !== undefined ?
      this.atualizar() : this.cadastrar()
  }

  public cadastrar() {
    this.loginService.cadastrarUsuario(this.cadastroForm, this.token).subscribe({
      next: (res) => {
        this.resposta = "Dados cadastrados com sucesso!"
        document.getElementById("botaoModal")?.click();
      },
      error: (err) => {
        this.resposta = "Erro ao cadastrar o usuário!";
        document.getElementById("botaoModal")?.click();
      }
    })
  }


  public atualizar() {
    this.loginService.atualizarUsuario(this.cadastroForm, this.token).subscribe({
      next: (res) => {
        this.resposta = "Dados atualizados com sucesso!"
        document.getElementById("botaoModal")?.click();
      },
      error: (err) => {
        this.resposta = "Erro ao atualizar o usuário!";
        document.getElementById("botaoModal")?.click();
      }
    })
  }

  public limparFormulario() {
    this.cadastroForm.reset();
    if (this.id !== null && this.id !== undefined) {
      this.cadastroForm.controls['id'].patchValue(this.id);
    } 
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro")) {
      this.router.navigate([`/usuarios/listar`]);
    }
  }
}
