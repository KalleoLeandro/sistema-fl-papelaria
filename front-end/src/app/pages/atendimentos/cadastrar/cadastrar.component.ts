import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormsModule, ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { AtendimentosService } from '@services/atendimentos.service';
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
  private atendimentoService = inject(AtendimentosService);

  public cadastroForm: FormGroup = this.formBuilder.group({
    id_equipamento: ['', ],
    data_inicio: ['', Validators.required],
    data_fim: ['', Validators.required],
    tipo_servico: [''],
    descricao: ['', Validators.required]
  });

  public resposta: string = "";
  public id: number | null = null;



  constructor() {
    this.id = this.activatedRoute.snapshot.paramMap.get('id') as unknown as number;
    this.cadastroForm.controls['id_equipamento'].patchValue(this.id);
  }


  public cadastrarAtendimento() {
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
