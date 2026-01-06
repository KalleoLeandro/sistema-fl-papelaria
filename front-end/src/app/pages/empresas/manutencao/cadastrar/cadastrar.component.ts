import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule, ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { LoginService } from '@services/login.service';
import { ManutencaoService } from '@services/manutencao.service';
import { UtilsService } from '@services/utils.service';
import { FlatpickrModule } from 'angularx-flatpickr';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { QuillModule } from 'ngx-quill';


@Component({
  selector: 'app-cadastrar',
  imports: [CommonModule, FormsModule, ReactiveFormsModule, FlatpickrModule, CurrencyMaskModule, QuillModule],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent {
  private formBuilder = inject(FormBuilder);
  private router = inject(Router);
  private activatedRoute = inject(ActivatedRoute);
  private manutencaoService = inject(ManutencaoService);
  private utilsService = inject(UtilsService);
  private loginService = inject(LoginService);
  public idManutencao: number | null;
  public idEquipamento: number | null;
  private token: string = sessionStorage.getItem('token') || '';
  public tipo_atendimento: string[] = ['Remoto', 'Presencial'];
  public executores = signal<any[]>([]);
  public listaExecutores = signal<any[]>([]);
  public mostrarOutro = signal(false);
  public outroNome = signal('');
  public cadastroForm: FormGroup = this.formBuilder.group({
    id: [''],
    id_equipamento: [''],
    data_inicio: ['', Validators.required],
    data_fim: ['', Validators.required],
    tipo_servico: [''],
    tipo_atendimento: [''],
    valor_servico: ['', Validators.required],
    descricao: ['', Validators.required],
    executores: ['']
  });

  public resposta: string = "";
  public id: number | null = null;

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
    this.idEquipamento = this.activatedRoute.snapshot.queryParamMap.get('id_equipamento') as unknown as number;
    this.idManutencao = this.activatedRoute.snapshot.queryParamMap.get('id_manutencao') as unknown as number;
    this.cadastroForm.controls['id'].patchValue(this.idManutencao);
    this.cadastroForm.controls['id_equipamento'].patchValue(this.idEquipamento);
    if (this.idManutencao != null && this.idManutencao != undefined) {
      this.carregarManutencao();
    }
    this.consultarExecutores();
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


  public cadastrar() {
    this.manutencaoService.cadastrarManutencao(this.cadastroForm, this.token).subscribe({
      next: (res) => {
        this.resposta = "Dados cadastrados com sucesso!";
        document.getElementById("botaoModal")?.click();
      },
      error: (err) => {
        this.resposta = "Erro ao cadastrar a manutenção!";
        document.getElementById("botaoModal")?.click();
      }
    })
  }

  public atualizar() {
    this.verificarDatas();
    this.manutencaoService.atualizarManutencao(this.cadastroForm, this.token).subscribe({
      next: (res) => {
        this.resposta = "Dados atualizados com sucesso!";
        document.getElementById("botaoModal")?.click();
      },
      error: (err) => {
        this.resposta = "Erro ao atualizar a manutenção!";
        document.getElementById("botaoModal")?.click();
      }
    })
  }

  public cadastrarAtualizarManutencao() {
    if (this.verificarFormularioValido()) {
      this.idManutencao !== null && this.idManutencao !== undefined ?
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

  public carregarManutencao() {
    this.manutencaoService.buscarPorId(this.idManutencao, this.token).subscribe({
      next: (response) => {
        this.cadastroForm.controls['id'].patchValue(response.id);
        this.cadastroForm.controls['id_equipamento'].patchValue(response.id_equipamento);
        this.cadastroForm.controls['data_inicio'].patchValue(new Date(response.data_inicio));
        this.cadastroForm.controls['data_fim'].patchValue(new Date(response.data_fim));
        this.cadastroForm.controls['tipo_servico'].patchValue(response.tipo_servico);
        this.cadastroForm.controls['tipo_atendimento'].patchValue(response.tipo_atendimento);
        this.cadastroForm.controls['valor_servico'].patchValue(response.valor_servico);
        this.cadastroForm.controls['descricao'].patchValue(response.descricao);
        this.cadastroForm.controls['executores'].patchValue(response.executores);
        this.listaExecutores.set(JSON.parse(response.executores));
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

  public redirecionar() {
    if (!this.resposta.includes("Erro")) {
      this.router.navigate([`/equipamentos/detalhes/${this.id}`],
        { queryParams: { aba: 2 } }
      )
    }
  }

  public limparFormulario() {
    if (this.id !== null && this.id !== undefined) {
      this.carregarManutencao();
    } else {
      this.cadastroForm.reset();
      this.cadastroForm.controls['id_equipamento'].patchValue(this.id);
    }
  }
}
