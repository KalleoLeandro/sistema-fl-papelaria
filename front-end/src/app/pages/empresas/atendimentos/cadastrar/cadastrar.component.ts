import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { AtendimentoService } from '@services/atendimento.service';
import { LoginService } from '@services/login.service';
import { UtilsService } from '@services/utils.service';
import { FlatpickrDirective } from 'angularx-flatpickr';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { QuillModule } from 'ngx-quill';

@Component({
  selector: 'app-cadastrar',
  imports: [CommonModule, FormsModule, ReactiveFormsModule, FlatpickrDirective, CurrencyMaskModule, QuillModule],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent {

  private formBuilder = inject(FormBuilder);
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private atendimentoService = inject(AtendimentoService);
  private loginService = inject(LoginService);
  private utilsService = inject(UtilsService);
  private token: string = sessionStorage.getItem('token') || '';
  public executores = signal<any[]>([]);
  public listaExecutores = signal<any[]>([]);
  public mostrarOutro = signal(false);
  public outroNome = signal('');
  public tipo_atendimento: string[] = ['Remoto', 'Presencial'];

  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [''],
    id_empresa: ['', Validators.required],
    data_inicio: ['', Validators.required],
    data_fim: ['', Validators.required],
    solicitante: ['', Validators.required],
    tipo_atendimento: ['', Validators.required],
    executores: ['', Validators.required],
    valor_servico: ['', Validators.required],
    descricao: ['', Validators.required]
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

  public id_empresa: number | undefined;
  public resposta: string = "";
  public id: number | null = null;



  readonly MAX_VALUE = 10000;

  private lastValidValues: Record<string, number> = {
    valor_servico: 0,
  };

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


  constructor() {
    this.id_empresa = this.activatedRoute.snapshot.queryParamMap.get('id_empresa') as unknown as number;
    this.id = this.activatedRoute.snapshot.queryParamMap.get('id') as unknown as number;
    this.cadastroForm.controls['id_empresa'].patchValue(this.id_empresa);
    this.cadastroForm.controls['id'].patchValue(this.id);
    if (this.id !== null) {
      this.carregarAtendimento();
    }
    this.consultarExecutores();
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

  public cadastrar() {
    this.atendimentoService.cadastrarAtendimento(this.cadastroForm, this.token).subscribe({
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

  public atualizar() {
    this.verificarDatas();
    this.atendimentoService.atualizarAtendimento(this.cadastroForm, this.token).subscribe({
      next: (res) => {
        this.resposta = "Dados atualizados com sucesso!";
        document.getElementById("botaoModal")?.click();
        this.limparFormulario();
      },
      error: (err) => {
        this.resposta = "Erro ao atualizar o atendimento!";
        document.getElementById("botaoModal")?.click();
      }
    })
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



  public cadastrarAtualizarNovoAtendimento() {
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

  public carregarAtendimento() {
    this.atendimentoService.buscarPorId(this.id, this.token).subscribe({
      next: (res) => {
        this.cadastroForm.controls['id'].patchValue(res.id);
        this.cadastroForm.controls['id_empresa'].patchValue(res.id_empresa);
        this.id_empresa = res.id_empresa;
        this.cadastroForm.controls['data_inicio'].patchValue(new Date(res.data_inicio));
        this.cadastroForm.controls['data_fim'].patchValue(new Date(res.data_fim));
        this.cadastroForm.controls['solicitante'].patchValue(res.solicitante);
        this.cadastroForm.controls['executores'].patchValue(res.executores);
        this.cadastroForm.controls['valor_servico'].patchValue(res.valor_servico);
        this.cadastroForm.controls['descricao'].patchValue(res.descricao);
        this.cadastroForm.controls['tipo_atendimento'].patchValue(res.tipo_atendimento);
        this.listaExecutores.set(JSON.parse(res.executores));
      },
      error: (err) => {
        console.log(err);
      }
    })
  }

  public redirecionar() {
    if (!this.resposta.includes("Erro")) {
      this.router.navigate([`/empresas/detalhes/${this.id_empresa}`],
        { queryParams: { aba: 3 } }
      )
    }
  }


  public limparFormulario() {
    if (this.id !== null && this.id !== undefined) {
      this.carregarAtendimento();
    } else {
      this.cadastroForm.reset();
      this.cadastroForm.controls['id_empresa'].patchValue(this.id_empresa);
    }
  }
}
