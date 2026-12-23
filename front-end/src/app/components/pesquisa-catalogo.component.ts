import { Component, Input, output } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Subject, of, switchMap, timer } from 'rxjs';

@Component({
  selector: 'app-pesquisa-catalogo',
  imports: [FormsModule, MatButtonModule, MatFormFieldModule, MatInputModule],
  styles: [`
    form { display: flex; flex-wrap: wrap; align-items: center; gap: .75rem; padding: 1rem 1.5rem 0; }
    mat-form-field { flex: 1 1 20rem; min-width: 0; }
  `],
  template: `
    <form role="search" (ngSubmit)="buscar()">
      <mat-form-field appearance="fill" subscriptSizing="dynamic">
        <mat-label>Pesquisar {{ alvo }}</mat-label>
        <input matInput type="search" name="pesquisa" autocomplete="off"
          [placeholder]="placeholder" [ngModel]="texto" (ngModelChange)="digitar($event)">
      </mat-form-field>
      <button mat-flat-button type="submit" class="btn btn-primary">Pesquisar</button>
      @if (texto) {
        <button mat-button type="button" (click)="digitar('')">Limpar</button>
      }
    </form>
  `
})
export class PesquisaCatalogoComponent {
  @Input({required: true}) alvo = '';
  @Input({required: true}) placeholder = '';
  @Input() texto = '';
  readonly pesquisar = output<string>();
  private readonly espera = new Subject<number>();

  constructor() {
    this.espera.pipe(
      switchMap(ms => ms ? timer(ms) : of(0)),
      takeUntilDestroyed()
    ).subscribe(() => this.pesquisar.emit(this.texto.trim()));
  }

  digitar(texto: string) {
    this.texto = texto;
    this.espera.next(texto.trim() ? 300 : 0);
  }

  buscar() {
    this.espera.next(0);
  }
}
