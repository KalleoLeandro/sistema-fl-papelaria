import { Component, inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';

@Component({
  standalone: true,
  imports: [MatDialogModule],
  template: `
    <section class="p-4">
      <h4 mat-dialog-title>Retomar OS cancelada?</h4>
      <p>Se houver orçamento, ele será reaberto e aprovado com os itens e valores salvos.</p>
      @if (destino === 6) {
        <p>A OS passará por Finalizado antes de seguir para a conclusão e a verificação de cobrança.</p>
      }
      <div class="d-flex flex-wrap gap-2 justify-content-end">
        <button type="button" class="btn btn-outline-primary" mat-dialog-close>Voltar</button>
        <button type="button" class="btn btn-primary" [mat-dialog-close]="true">Confirmar e prosseguir</button>
      </div>
    </section>`
})
export class ConfirmarRetomadaComponent {
  readonly destino = inject<number>(MAT_DIALOG_DATA);
}
