import { Component, inject, OnInit } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { environment } from '@environments/environment';
import { ToastService } from '@services/toast.service';

type Textos = Record<'ORDEM_SERVICO' | 'VENDA' | 'ORCAMENTO' | 'EMPRESA_OS' | 'GARANTIA_OS', string>;

@Component({
  standalone: true,
  imports: [FormsModule],
  template: `
    <div class="page-shell">
      <section class="card page-card">
        <header class="card-header py-3 page-heading">
          <h2>Textos padrões de PDF</h2>
        </header>
        <div class="card-body">
          @if (erro) {
            <p role="alert">Não foi possível carregar os textos.</p>
            <button class="btn btn-primary" (click)="carregar()">Tentar novamente</button>
          } @else if (textos) {
            <p>Configure o cabeçalho da OS e do orçamento e os textos finais dos documentos. Deixe o campo vazio para remover o texto.</p>
            <form #form="ngForm" (ngSubmit)="salvar()">
              <div class="mb-4">
                <label class="form-label fw-bold" for="empresa-os">Dados da empresa no cabeçalho da OS, venda e do orçamento</label>
                <textarea class="form-control" rows="5" id="empresa-os" name="empresaOs" maxlength="300"
                  placeholder="CNPJ, endereço, telefone e e-mail" [(ngModel)]="textos.EMPRESA_OS" [readonly]="salvando"></textarea>
                <small>Até 300 caracteres e 6 linhas, abaixo do título da empresa, à esquerda.</small>
              </div>
              @for (campo of campos; track campo.tipo) {
                <div class="mb-3">
                  <label class="form-label fw-bold" [for]="campo.tipo">{{ campo.nome }}</label>
                  <textarea class="form-control" rows="5" [id]="campo.tipo" [name]="campo.tipo"
                    [(ngModel)]="textos[campo.tipo]" [readonly]="salvando"></textarea>
                </div>
              }
              <button class="btn btn-primary" type="submit" [disabled]="salvando">
                {{ salvando ? 'Salvando…' : 'Salvar' }}
              </button>
            </form>
          } @else {
            <p role="status">Carregando textos…</p>
          }
        </div>
      </section>
    </div>
  `
})
export class TextosPdfComponent implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly toast = inject(ToastService);
  private readonly url = environment.apiUrl + '/config/textos-pdf';
  readonly campos = [
    { tipo: 'ORDEM_SERVICO', nome: 'OS de entrada · Condições de serviço' },
    { tipo: 'GARANTIA_OS', nome: 'Via do cliente · Termo de garantia' },
    { tipo: 'VENDA', nome: 'Venda' },
    { tipo: 'ORCAMENTO', nome: 'Orçamento' }
  ] as const;
  textos?: Textos;
  erro = false;
  salvando = false;

  ngOnInit() { this.carregar(); }

  carregar() {
    this.erro = false;
    this.http.get<Textos>(this.url, { withCredentials: true }).subscribe({
      next: textos => this.textos = textos,
      error: () => this.erro = true
    });
  }

  salvar() {
    if (!this.textos || this.salvando) return;
    if (this.textos.EMPRESA_OS.trimEnd().split(/\r?\n/).length > 6) {
      this.toast.warning('Use até seis linhas nos dados da empresa.');
      return;
    }
    this.textos.EMPRESA_OS = this.textos.EMPRESA_OS.trimEnd();
    this.salvando = true;
    this.http.put<void>(this.url, this.textos, { withCredentials: true }).subscribe({
      next: () => {
        this.salvando = false;
        this.toast.success('Textos salvos.');
      },
      error: erro => {
        this.salvando = false;
        this.toast.error(erro.error?.message || 'Não foi possível salvar os textos.');
      }
    });
  }
}
