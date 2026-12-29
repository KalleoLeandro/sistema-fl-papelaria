import { Component, ViewChild, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatInputModule } from '@angular/material/input';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { CodigosProdutoComponent, normalizarCodigos } from '@components/codigos-produto.component';
import { DetalhesProdutoComponent } from '@components/detalhes-produto.component';
import { DetalhesProduto, descricaoProduto } from '@models/detalhes-produto';
import { Produto } from '@models/produto';
import { ServicoComercial } from '@models/servico-comercial';
import { ProdutoService } from '@services/produto.service';
import { ServicoComercialService } from '@services/servico-comercial.service';
import { getHttpErrorMessage } from '@utils/http-error.util';

export type CadastroCriado = Produto | ServicoComercial;
export interface DadosCadastro {
  tipo: 'PRODUTO' | 'SERVICO';
  pesquisa: string;
}

@Component({
  selector: 'app-cadastro-rapido',
  imports: [FormsModule, MatDialogModule, MatInputModule, CurrencyMaskModule,
    DetalhesProdutoComponent, CodigosProdutoComponent],
  templateUrl: './cadastro-rapido.component.html',
  styles: [`
    :host {display:block;background:var(--fl-panel);color:var(--fl-ink)}
    h2, mat-dialog-content {color:inherit}
    .campos {display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,180px),1fr));gap:.75rem}
    mat-form-field {width:100%;min-width:0}
    mat-dialog-actions {gap:.75rem;padding:1rem}
    details {margin-top:1rem}
    summary {margin-bottom:1rem}
  `]
})
export class CadastroRapidoComponent {
  @ViewChild(DetalhesProdutoComponent) private detalhesProduto?: DetalhesProdutoComponent;
  private readonly dialog = inject(MatDialogRef<CadastroRapidoComponent, CadastroCriado>);
  private readonly produtos = inject(ProdutoService);
  private readonly servicos = inject(ServicoComercialService);
  private readonly dados = inject<DadosCadastro>(MAT_DIALOG_DATA);
  readonly produto = this.dados.tipo === 'PRODUTO';
  private readonly barras = this.produto && /^\d{8,14}$/.test(this.dados.pesquisa);
  nome = this.barras ? '' : this.dados.pesquisa.slice(0, 120);
  codigos = this.barras ? [this.dados.pesquisa] : [];
  detalhes: DetalhesProduto = {};
  descricao = '';
  valor = 0;
  custo = 0;
  estoque = 0;
  unidade = 'UN';
  ncm = '';
  salvando = false;
  erro = '';

  @ViewChild(CodigosProdutoComponent) private editorCodigos?: CodigosProdutoComponent;

  salvar() {
    if (this.salvando) return;
    if (this.editorCodigos?.pendente) {
      this.erro = 'Adicione ou apague o código de barras digitado antes de salvar.';
      return;
    }
    if (this.detalhesProduto?.pendente) {
      this.erro = 'Selecione uma opção cadastrada ou cancele a edição de categoria, marca ou fornecedor.';
      return;
    }
    const nome = this.nome.trim();
    if (!nome || !Number.isFinite(this.valor) || this.valor < 0 || this.valor >= 1e10) {
      this.erro = 'Informe o nome e um preço válido.';
      return;
    }
    if (this.produto && (!Number.isFinite(this.custo) || this.custo < 0 || this.custo >= 1e10)) {
      this.erro = 'Informe um preço de custo válido.';
      return;
    }
    if (this.produto && (!this.unidade.trim() || !Number.isInteger(this.estoque) ||
        this.estoque < 0 || this.estoque >= 1e9 || (this.ncm && !/^\d{8}$/.test(this.ncm)))) {
      this.erro = 'Confira a unidade, o estoque inteiro e o NCM (opcional, com 8 dígitos).';
      return;
    }

    const base = { nome, descricao: this.descricao.trim(), ativo: true };
    const item = this.produto ? {
      ...base, valor_venda: this.valor, valor_custo: this.custo, unidade_medida: this.unidade.trim(),
      estoque_atual: this.estoque, estoque_minimo: 0, ncm: this.ncm || null,
      detalhes: this.detalhes, codigosAdicionais: normalizarCodigos(this.codigos)
    } : { ...base, valor_padrao: this.valor };

    this.salvando = this.dialog.disableClose = true;
    this.erro = '';
    const cadastro = 'valor_venda' in item ? this.produtos.cadastrar(item) : this.servicos.cadastrar(item);
    cadastro.subscribe({
      next: codigo => this.dialog.close({
        ...item, codigo: String(codigo).padStart(6, '0'),
        descricao: this.produto ? descricaoProduto(this.detalhes, base.descricao) : base.descricao
      }),
      error: erro => {
        this.salvando = this.dialog.disableClose = false;
        this.erro = getHttpErrorMessage(erro, 'Não foi possível salvar o cadastro.');
      }
    });
  }
}
