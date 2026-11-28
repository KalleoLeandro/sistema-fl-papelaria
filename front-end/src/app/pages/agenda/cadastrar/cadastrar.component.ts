import { CommonModule } from '@angular/common';
import { CORES_AGENDAMENTO } from '@models/agendamento-cores';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormSubmitLoaderComponent } from '@components/form-submit-loader/form-submit-loader.component';
import { AgendamentoService } from '@services/agendamento.service';
import { ToastService } from '@services/toast.service';

@Component({
  selector: 'app-agenda-cadastrar',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    FormSubmitLoaderComponent
  ],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent implements OnInit {
  private readonly formBuilder = inject(FormBuilder);
  private readonly activatedRoute = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly agendamentoService = inject(AgendamentoService);
  private readonly toastService = inject(ToastService);

  public agendamentoId: number | null = null;
  public salvando = false;
  public tipoCarregado?: string;
  public tiposTarefa: string[] = [];
  public mostrandoCampoTipo = false;
  public alterandoTipos = false;
  public tipoEmEdicao?: string;
  public readonly novoTipo = this.formBuilder.nonNullable.control('', Validators.maxLength(100));

  public get tipoSelecionadoEditavel(): boolean {
    return this.tiposTarefa.includes(this.cadastroForm.controls.tipoTarefa.value ?? '');
  }

  public readonly fusos = Intl.supportedValuesOf('timeZone');

  public readonly cores = CORES_AGENDAMENTO;

  public cadastroForm = this.formBuilder.group({
    titulo: ['', Validators.required],
    tipoTarefa: ['', Validators.required],
    inicio: ['', Validators.required],
    fim: ['', Validators.required],
    fuso: ['America/Sao_Paulo', Validators.required],
    diaInteiro: [false],
    local: [''],
    cor: [''],
    concluido: [false],
    detalhes: ['']
  });

  public ngOnInit(): void {
    this.carregarTipos();
    const idParam = this.activatedRoute.snapshot.paramMap.get('id');
    this.agendamentoId = idParam ? Number(idParam) : null;

    if (!this.agendamentoId) {
      return;
    }

    this.carregarAgendamento();
  }

  public abrirEdicaoTipo(): void {
    if (!this.tipoSelecionadoEditavel) return;
    this.tipoEmEdicao = this.cadastroForm.controls.tipoTarefa.value!;
    this.novoTipo.setValue(this.tipoEmEdicao);
    this.mostrandoCampoTipo = true;
  }

  public fecharCampoTipo(): void {
    this.tipoEmEdicao = undefined;
    this.novoTipo.reset();
    this.mostrandoCampoTipo = false;
  }

  public salvarTipo(): void {
    const nome = this.novoTipo.value.trim();
    if (!nome || this.novoTipo.invalid || this.alterandoTipos) {
      return;
    }

    this.alterandoTipos = true;
    const anterior = this.tipoEmEdicao;
    const request = anterior
      ? this.agendamentoService.editarTipo(anterior, nome)
      : this.agendamentoService.adicionarTipo(nome);
    request.subscribe({
      next: ({ nome: tipo }) => {
        const outrosTipos = this.tiposTarefa.filter(item => item !== anterior && item !== tipo);
        this.tiposTarefa = [...outrosTipos, tipo].sort((a, b) => a.localeCompare(b, 'pt-BR'));
        if (anterior && this.tipoCarregado === anterior) {
          this.tipoCarregado = tipo;
        }
        this.cadastroForm.controls.tipoTarefa.setValue(tipo);
        this.fecharCampoTipo();
        this.alterandoTipos = false;
      },
      error: error => {
        this.alterandoTipos = false;
        this.toastService.error(error.status === 409 ? 'J? existe um tipo com esse nome.' : 'N?o foi poss?vel salvar o tipo.');
      }
    });
  }

  private carregarTipos(): void {
    this.alterandoTipos = true;
    this.agendamentoService.listarTipos().subscribe({
      next: tipos => {
        this.tiposTarefa = tipos;
        this.alterandoTipos = false;
      },
      error: () => {
        this.alterandoTipos = false;
        this.toastService.error('Não foi possível carregar os tipos de agendamento.');
      }
    });
  }

  public salvar(): void {
    if (this.salvando || this.alterandoTipos) {
      return;
    }

    if (this.cadastroForm.invalid) {
      this.cadastroForm.markAllAsTouched();
      return;
    }

    const form = this.cadastroForm.getRawValue();
    const inicio = form.diaInteiro ? `${form.inicio}T00:00` : form.inicio!;
    const fim = form.diaInteiro ? `${form.fim}T00:00` : form.fim!;
    if (fim <= inicio) {
      this.toastService.error('O término deve ser posterior ao início.');
      return;
    }

    const payload = {
      ...(this.agendamentoId ? { id: this.agendamentoId } : {}),
      titulo: form.titulo!,
      tipo_tarefa: form.tipoTarefa!,
      data_agendamento: inicio,
      data_fim: fim,
      fuso_horario: form.fuso!,
      dia_inteiro: !!form.diaInteiro,
      local_evento: form.local ?? '',
      ...(!this.agendamentoId || this.cadastroForm.controls.cor.dirty ? { cor_google: form.cor ?? '' } : {}),
      detalhes: form.detalhes ?? '',
      concluido: !!form.concluido
    };
    const request$ = this.agendamentoId
      ? this.agendamentoService.atualizar(payload)
      : this.agendamentoService.cadastrar(payload);

    this.salvando = true;
    request$.subscribe({
      next: () => {
        this.toastService.success(this.agendamentoId ? 'Agendamento atualizado com sucesso.' : 'Agendamento cadastrado com sucesso.');
        this.router.navigate(this.agendamentoId ? ['/agenda/detalhes', this.agendamentoId] : ['/agenda']);
      },
      error: () => {
        this.salvando = false;
        this.toastService.error('NÃ£o foi possÃ­vel salvar o agendamento.');
      }
    });
  }

  public limpar(): void {
    if (!this.agendamentoId) {
      this.cadastroForm.reset({ fuso: 'America/Sao_Paulo', diaInteiro: false, concluido: false, cor: '' });
      return;
    }

    this.carregarAgendamento();
  }

  public mudarDiaInteiro(diaInteiro: boolean): void {
    const ajustar = (valor: string | null) => valor
      ? diaInteiro ? valor.slice(0, 10) : `${valor.slice(0, 10)}T00:00`
      : '';
    this.cadastroForm.patchValue({
      inicio: ajustar(this.cadastroForm.controls.inicio.value),
      fim: ajustar(this.cadastroForm.controls.fim.value)
    });
  }

  public get tituloPagina(): string {
    return this.agendamentoId ? 'Atualizar agendamento' : 'Cadastrar agendamento';
  }

  public get subtituloPagina(): string {
    return this.agendamentoId
      ? 'Ajuste os dados do compromisso salvo no backend.'
      : 'Preencha as informaÃ§Ãµes para incluir um novo compromisso na agenda.';
  }

  private carregarAgendamento(): void {
    if (!this.agendamentoId) {
      return;
    }

    this.agendamentoService.buscarPorId(this.agendamentoId).subscribe({
      next: (agendamento) => {
        this.tipoCarregado = agendamento.tipo_tarefa;
        this.cadastroForm.patchValue({
          titulo: agendamento.titulo,
          tipoTarefa: agendamento.tipo_tarefa,
          inicio: agendamento.data_agendamento?.slice(0, agendamento.dia_inteiro ? 10 : 16),
          fim: agendamento.data_fim?.slice(0, agendamento.dia_inteiro ? 10 : 16) ?? '',
          fuso: agendamento.fuso_horario ?? 'America/Sao_Paulo',
          diaInteiro: !!agendamento.dia_inteiro,
          local: agendamento.local_evento ?? '',
          cor: agendamento.cor_google ?? '',
          concluido: agendamento.concluido,
          detalhes: agendamento.detalhes
        });
        this.cadastroForm.controls.cor.markAsPristine();
      },
      error: () => {
        this.toastService.error('Agendamento nÃ£o encontrado.');
        this.router.navigate(['/agenda']);
      }
    });
  }
}
