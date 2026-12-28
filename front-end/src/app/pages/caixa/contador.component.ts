import { CurrencyPipe } from '@angular/common';
import { ComercialService, ContagemDinheiro } from '@services/comercial.service';
import { Component, inject } from '@angular/core';

@Component({
  selector: 'app-contador',
  standalone: true,
  imports: [CurrencyPipe],
  templateUrl: './contador.component.html',
  styleUrl: './contador.component.css'
})
export class ContadorComponent {
  private readonly comercial = inject(ComercialService);
  grupos: { nome: string; itens: ContagemDinheiro[] }[] = [];
  ocupado = false;
  erro = '';

  abrir(janela: HTMLDialogElement): void {
    if (this.ocupado) return;
    this.erro = '';
    this.ocupado = true;
    this.comercial.contagem().subscribe({
      next: itens => {
        this.ocupado = false;
        this.grupos = [
          { nome: 'Moedas', itens: itens.filter(i => i.tipo === 'MOEDA') },
          { nome: 'Cédulas', itens: itens.filter(i => i.tipo === 'CEDULA') }
        ];
        janela.showModal();
      },
      error: () => {
        this.ocupado = false;
        this.erro = 'Não foi possível carregar a contagem. Tente novamente.';
      }
    });
  }

  salvar(janela: HTMLDialogElement, limpar = false): void {
    if (this.ocupado) return;
    this.ocupado = true;
    this.erro = '';
    const itens = this.grupos.flatMap(g => g.itens);
    this.comercial.salvarContagem(limpar ? itens.map(i => ({ ...i, quantidade: 0 })) : itens).subscribe({
      next: () => {
        this.ocupado = false;
        if (limpar) {
          for (const item of itens) item.quantidade = 0;
        } else {
          janela.close();
        }
      },
      error: () => {
        this.ocupado = false;
        this.erro = 'Não foi possível salvar. Confira a conexão e tente novamente.';
      }
    });
  }

  get totalCentavos(): number {
    return this.grupos.reduce((soma, grupo) => soma + grupo.itens.reduce(
      (subtotal, item) => subtotal + item.centavos * item.quantidade, 0), 0);
  }

  quantidade(campo: HTMLInputElement): number {
    if (!/^\d{0,9}$/.test(campo.value)) campo.value = '';
    return Number(campo.value);
  }
}
