import { CodigoInternoPipe } from '@utils/codigo';
import { Component, DestroyRef, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatDialog, MatDialogRef } from '@angular/material/dialog';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { Cliente, codigoDoCliente } from '@models/cliente';
import { ComercialService } from '@services/comercial.service';
import { CadastrarClienteComponent, ClienteCadastrado, DadosNovoCliente } from '../../clientes/cadastrar/cadastrar-cliente.component';

@Component({
  standalone: true,
  imports: [CodigoInternoPipe, FormsModule],
  template: `
    <section class="card p-4">
      <header class="d-flex align-items-center gap-3 mb-3">
        <h2 class="h5 mb-0">Cliente</h2>
        @if (podeCadastrar) {
          <button type="button" class="btn btn-primary rounded-circle" title="Cadastrar cliente"
            aria-label="Cadastrar cliente" [disabled]="ocupado" (click)="cadastrar()">
            <i class="fa-solid fa-plus" aria-hidden="true"></i>
          </button>
        }
        <button class="btn-close ms-auto" aria-label="Fechar" (click)="modal.close()"></button>
      </header>
      <form (ngSubmit)="buscar()">
        <label for="busca-cliente-os" class="form-label">Nome, CPF ou CNPJ</label>
        <div class="d-flex gap-2">
          <input id="busca-cliente-os" class="form-control" name="termo" autocomplete="off"
            [(ngModel)]="termo" (ngModelChange)="resultados = []; aviso = ''" [readonly]="ocupado">
          <button class="btn btn-primary" type="submit" [disabled]="ocupado || !termo.trim()">Buscar</button>
        </div>
      </form>
      <div role="status" class="mt-2">{{ ocupado ? 'Consultando…' : aviso }}</div>
      <div class="list-group overflow-auto" style="max-height: 45vh">
        @for (cliente of resultados; track cliente.id) {
          <button type="button" class="list-group-item list-group-item-action" (click)="modal.close(cliente)">
            <strong>{{ codigo(cliente) | codigoInterno }} · {{ cliente.nome || cliente.razao_social }}</strong>
            <small class="d-block">{{ cliente.documento }}</small>
          </button>
        }
      </div>
    </section>
  `
})
export class SelecionarClienteComponent {
  readonly modal = inject(MatDialogRef<SelecionarClienteComponent, Cliente>);
  private readonly dialog = inject(MatDialog);
  private readonly comercial = inject(ComercialService);
  private readonly destroy = inject(DestroyRef);
  readonly podeCadastrar = ['ADMIN', 'DEV', 'COMERCIAL'].includes(sessionStorage.getItem('perfil') ?? '');
  readonly codigo = codigoDoCliente;
  termo = '';
  ocupado = false;
  aviso = '';
  resultados: Cliente[] = [];

  private get documento() {
    return /^[\d.\s/-]+$/.test(this.termo) ? this.termo.replace(/\D/g, '') : '';
  }

  buscar() {
    if (this.ocupado || !this.termo.trim()) return;
    this.ocupado = true;
    this.comercial.buscarCliente(this.termo.trim(), this.documento.length === 14 ? 'j' : undefined)
      .pipe(takeUntilDestroyed(this.destroy), finalize(() => this.ocupado = false))
      .subscribe({
        next: clientes => {
          this.resultados = clientes;
          this.aviso = clientes.length ? '' : 'Cliente não encontrado.' + (this.podeCadastrar ? ' Use + para cadastrar.' : '');
        },
        error: () => this.aviso = 'Não foi possível buscar clientes. Tente novamente.'
      });
  }

  cadastrar() {
    if (this.ocupado || !this.podeCadastrar) return;
    this.dialog.open<CadastrarClienteComponent, DadosNovoCliente, ClienteCadastrado>(CadastrarClienteComponent, {
      width: '1050px', maxWidth: '96vw', maxHeight: '92dvh', ariaLabel: 'Cadastro de cliente',
      data: { nome: this.documento ? '' : this.termo.trim(), documento: this.documento }
    }).afterClosed().pipe(takeUntilDestroyed(this.destroy)).subscribe(cadastro => {
      if (!cadastro) return;
      this.ocupado = true;
      this.termo = cadastro.documento;
      this.resultados = [];
      const falha = () => this.aviso = 'Cliente cadastrado. Busque pelo documento para selecioná-lo.';
      this.comercial.buscarClientePorDocumento(cadastro.documento, cadastro.tipo)
        .pipe(takeUntilDestroyed(this.destroy), finalize(() => this.ocupado = false))
        .subscribe({ next: cliente => cliente ? this.modal.close(cliente) : falha(), error: falha });
    });
  }
}
