import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormsModule, ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { EmpresasService } from '@services/empresas.service';
import { EquipamentoService } from '@services/equipamento.service';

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
  private equipamentoService = inject(EquipamentoService);
  public id_empresa:number | undefined;

  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [{ value: '', disabled: true }],
    nome_maquina: ['', Validators.required],
    setor: ['', Validators.required],
    placa_mae:['', Validators.required],
    processador: ['', Validators.required],
    memoria: ['', Validators.required],    
    hd_ssd:['', Validators.required] ,    
    fonte: ['', Validators.required],
    gabinete: [''],    
    id_empresa: ['', Validators.required]
  });

  public resposta: string = "";
  public id: number | null = null;



  constructor() {
    this.id_empresa = this.activatedRoute.snapshot.queryParamMap.get('id_empresa') as unknown as number;
    this.cadastroForm.controls['id_empresa'].patchValue(this.id_empresa);    
  }


  public carregarEquipamento() {
    /*
    this.empresaService.buscarPorId(this.id).subscribe({
      next: (response) => {
        this.cadastroForm.controls['id'].patchValue(response.id);
        this.cadastroForm.controls['nome'].patchValue(response.nome);        
        this.cadastroForm.controls['cnpj'].patchValue(response.cnpj);
        this.cadastroForm.controls['inscricao'].patchValue(response.inscricao);
      },
      error: (error) => {
        console.log(error);
      }
    })*/
  }


  public cadastrarAtualizarEquipamento() {
    this.equipamentoService.cadastrarEquipamento(this.cadastroForm).subscribe({
      next: (res) => {
        this.resposta = "Dados cadastrados com sucesso!";
        document.getElementById("botaoModal")?.click();
      },
      error: (err) => {
        this.resposta = "Erro ao cadastrar o equipamento!";
        document.getElementById("botaoModal")?.click();
      }
    })
    //this.redirecionar();
    /*(this.id !== null && this.id !== undefined ?
      this.loginService.atualizarUsuario(this.cadastroForm)
      : this.loginService.cadastrarUsuario(this.cadastroForm)).subscribe({
        next: (res) => {
          this.id != null && this.id != undefined ? this.resposta = "Dados atualizados com sucesso!" : this.resposta = "Dados cadastrados com sucesso!";
          document.getElementById("botaoModal")?.click();
        },
        error: (err) => {
          this.id != null && this.id != undefined ? this.resposta = "Erro ao atualizar o usuário!" : this.resposta = "Erro ao cadastrar o usuário!";
          document.getElementById("botaoModal")?.click();
        }
      });
    */
  }

  public limparFormulario() {
    this.cadastroForm.reset();    
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro")) {
      this.router.navigate(['/']);
    }
  }
}
