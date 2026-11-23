import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Router } from '@angular/router';
import { FormSubmitLoaderComponent } from '@components/form-submit-loader/form-submit-loader.component';
import { AgendamentoService } from '@services/agendamento.service';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { ToastService } from '@services/toast.service';

@Component({
  selector: 'app-agenda-cadastrar',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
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
  private readonly navigationHistoryService = inject(NavigationHistoryService);
  private readonly toastService = inject(ToastService);

  public agendamentoId: number | null = null;
  public salvando = false;
  public tipoCarregado?: string;
  public readonly tiposTarefa = this.agendamentoService.tiposTarefa;

  public readonly fusos = Intl.supportedValuesOf('timeZone');

  public cadastroForm = this.formBuilder.group({
    titulo: ['', Validators.required],
    tipoTarefa: ['', Validators.required],
    inicio: ['', Validators.required],
    fim: ['', Validators.required],
    fuso: ['America/Sao_Paulo', Validators.required],
    diaInteiro: [false],
    local: [''],
    concluido: [false],
    detalhes: ['']
  });

  public ngOnInit(): void {
    const idParam = this.activatedRoute.snapshot.paramMap.get('id');
    this.agendamentoId = idParam ? Number(idParam) : null;

    if (!this.agendamentoId) {
      return;
    }

    this.carregarAgendamento();
  }

  public salvar(): void {
    if (this.salvando) {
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
      this.cadastroForm.reset({ fuso: 'America/Sao_Paulo', diaInteiro: false, concluido: false });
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

  public voltar(): void {
    this.navigationHistoryService.navigateBack('/agenda');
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
          concluido: agendamento.concluido,
          detalhes: agendamento.detalhes
        });
      },
      error: () => {
        this.toastService.error('Agendamento nÃ£o encontrado.');
        this.router.navigate(['/agenda']);
      }
    });
  }
}
