import { Directive, ElementRef, EventEmitter, HostListener, Input, Output, inject } from '@angular/core';

const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

@Directive({ selector: 'input[valorReais]', standalone: true, host: { inputmode: 'decimal' } })
export class ValorReaisDirective {
  private readonly campo = inject(ElementRef<HTMLInputElement>).nativeElement;
  private valor = 0;
  private edicao = '';
  private ativo = false;
  @Output() readonly valorReaisChange = new EventEmitter<number>();

  @Input() set valorReais(valor: number) {
    this.valor = valor || 0;
    if (!this.ativo) this.campo.value = moeda.format(this.valor);
  }

  @HostListener('focus')
  editar() {
    this.ativo = true;
    this.edicao = this.valor ? String(this.valor).replace('.', ',') : '';
    this.campo.value = this.edicao;
    this.campo.select();
  }

  @HostListener('input')
  atualizar() {
    let texto = this.campo.value.replace(/^R\$\s*/, '').trim();
    if (/^\d{1,3}(\.\d{3})+,\d{1,2}$/.test(texto)) texto = texto.replaceAll('.', '');
    texto = texto.replace('.', ',').replace(/^,/, '0,');
    if (!/^\d*(,\d{0,2})?$/.test(texto) || !Number.isSafeInteger(Math.round(Number(texto.replace(',', '.')) * 100))) {
      this.campo.value = this.edicao;
      return;
    }
    this.edicao = texto;
    if (this.campo.value !== texto) this.campo.value = texto;
    this.valor = Number(texto.replace(',', '.'));
    this.valorReaisChange.emit(this.valor);
  }

  @HostListener('blur')
  formatar() {
    this.ativo = false;
    this.campo.value = moeda.format(this.valor);
  }
}
