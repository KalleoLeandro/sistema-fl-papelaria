import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { AtendimentoService } from '@services/atendimento.service';
import { FlatpickrModule } from 'angularx-flatpickr';

@Component({
  selector: 'app-cadastrar',
  imports: [CommonModule, FormsModule, ReactiveFormsModule, FlatpickrModule],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent {

  private formBuilder = inject(FormBuilder);
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private atendimentoService = inject(AtendimentoService);

  public cadastroForm: FormGroup = this.formBuilder.group({
    id_empresa: ['', Validators.required],
    data_inicio: ['', Validators.required],
    data_fim: ['', Validators.required],
    solicitante: ['', Validators.required],
    executor: ['', Validators.required],
    descricao: ['', Validators.required]
  });

  public id_empresa:number | undefined;
  public resposta: string = "";
  public id: number | null = null;



  constructor() {
    this.id_empresa = this.activatedRoute.snapshot.queryParamMap.get('id_empresa') as unknown as number;
    this.cadastroForm.controls['id_empresa'].patchValue(this.id_empresa);
  }

   public cadastrarNovoAtendimento() {
    this.atendimentoService.cadastrarAtendimento(this.cadastroForm).subscribe({
      next: (res) => {
        this.resposta = "Dados cadastrados com sucesso!";
        document.getElementById("botaoModal")?.click();
        this.limparFormulario();
      },
      error: (err) => {
        this.resposta = "Erro ao cadastrar o atendimento!";
        document.getElementById("botaoModal")?.click();
      }
    })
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
