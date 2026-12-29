import { CodigoInternoPipe } from '@utils/codigo';
import { cestValido, complementoProduto } from '@models/detalhes-produto';
import { DetalhesProdutoComponent } from '@components/detalhes-produto.component';
import { getHttpErrorMessage } from '@utils/http-error.util';
import { CodigosProdutoComponent, normalizarCodigos } from '@components/codigos-produto.component';
import { CommonModule } from '@angular/common';
import { Component, ElementRef, OnInit, ViewChild, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { CurrencyMaskModule } from 'ng2-currency-mask';
import { finalize } from 'rxjs';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ImagemManagerComponent } from '@components/imagem-manager/imagem-manager.component';
import { FormSubmitLoaderComponent } from '@components/form-submit-loader/form-submit-loader.component';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { ProdutoPayload, ProdutoService } from '@services/produto.service';
import { ToastService } from '@services/toast.service';

@Component({
  selector: 'app-produtos-cadastrar',
  imports: [CodigoInternoPipe, RouterLink, DetalhesProdutoComponent, CodigosProdutoComponent, CommonModule, FormsModule, CurrencyMaskModule, MatButtonModule, MatCheckboxModule, MatFormFieldModule, MatInputModule, FormSubmitLoaderComponent, ImagemManagerComponent],
  templateUrl: './cadastrar.component.html',
  styleUrl: './cadastrar.component.css'
})
export class CadastrarComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  @ViewChild('campoNome') private campoNome?: ElementRef<HTMLInputElement>;
  @ViewChild(DetalhesProdutoComponent) private detalhes?: DetalhesProdutoComponent;
  @ViewChild(CodigosProdutoComponent) private barras?: CodigosProdutoComponent;

  private readonly navigationHistoryService = inject(NavigationHistoryService);
  private readonly produtoService = inject(ProdutoService);
  private readonly toastService = inject(ToastService);

  public codigoProduto: number | null = null;
  public salvando = false;
  public estoqueOriginal = 0;
  private valorVendaOriginal = 0;
  public complemento = '';
  public readonly moneyMaskOptions = { prefix: 'R$ ', thousands: '.', decimal: ',', align: 'left', allowNegative: false };
  /** Produto recém-cadastrado, cujos dados continuam no formulário como modelo. */
  public ultimo: { codigo: number; nome: string } | null = null;
  public origem: number | null = null;
  protected modelo = '';
  public form: ProdutoPayload = this.formVazio();

  private formVazio(): ProdutoPayload {
    return {
      codigo: '',
      nome: '',
      descricao: '',
      unidade_medida: 'UN',
      valor_custo: 0,
      valor_venda: 0,
      estoque_atual: 0,
      estoque_minimo: 0,
      ativo: true
    };
  }

  get bloqueado(): boolean {
    return this.salvando || (this.codigoProduto !== null && !this.form.codigo) || (!!this.origem && !this.modelo);
  }

  ngOnInit(): void {
    const origem = this.route.snapshot.paramMap.get('origem');
    const parametro = origem ?? this.route.snapshot.paramMap.get('codigo');
    if (parametro === null) return;
    if (!/^[0-9]{1,10}$/.test(parametro) || Number(parametro) < 1 || Number(parametro) > 2147483647) {
      this.toastService.error('Código de produto inválido.');
      this.voltar();
      return;
    }
    if (origem) this.origem = Number(origem);
    else this.codigoProduto = Number(parametro);
    this.carregar();
  }

  public clonarProduto(): void {
    if (!this.bloqueado && this.codigoProduto) {
      this.router.navigate(['/produtos/clonar', this.codigoProduto]);
    }
  }

  public salvar(clonar = false): void {
    if (this.bloqueado) return;
    if (this.barras?.pendente) {
      this.toastService.warning('Adicione ou apague o código de barras digitado antes de salvar.');
      return;
    }
    if (this.detalhes?.pendente) {
      this.toastService.warning('Selecione uma opção cadastrada ou cancele a edição de categoria, marca ou fornecedor.');
      return;
    }
    const nome = this.form.nome.trim();
    const unidade = this.form.unidade_medida?.trim();
    const { valor_venda: valorVenda, estoque_atual: estoqueAtual, estoque_minimo: estoqueMinimo } = this.form;
    if (!nome || !unidade) {
      this.toastService.warning('Informe o nome e a unidade do produto.');
      return;
    }
    if (valorVenda == null || !Number.isFinite(valorVenda) || valorVenda < 0) {
      this.toastService.warning('Informe um preço de venda válido.');
      return;
    }
    const valorCusto = this.form.valor_custo ?? 0;
    if (!Number.isFinite(valorCusto) || valorCusto < 0 || (this.codigoProduto === null && valorCusto === 0)) {
      this.toastService.warning('Informe o preço de custo do produto.');
      return;
    }
    if (estoqueAtual == null || estoqueMinimo == null || estoqueMinimo < 0 ||
        (estoqueAtual < 0 && estoqueAtual !== this.estoqueOriginal) ||
        ![estoqueAtual, estoqueMinimo].every(n => Number.isFinite(n) && Number(n.toFixed(3)) === n)) {
      this.toastService.warning('Confira os saldos de estoque. Use até três casas decimais.');
      return;
    }
    const edicao = {
      nome, unidade, valorVenda, valorCusto, estoqueAtual, estoqueMinimo, ativo: this.form.ativo ?? true,
      estoqueOriginal: this.estoqueOriginal, valorVendaOriginal: this.valorVendaOriginal
    };
    const ncm = this.form.ncm?.trim() || '';
    if (ncm && !/^[0-9]{8}$/.test(ncm)) {
      this.toastService.warning('Informe os oito dígitos do NCM ou deixe em branco.');
      return;
    }
    if (!cestValido(this.form.detalhes)) {
      this.toastService.warning('Informe o CEST com 6 ou 7 dígitos ou deixe em branco.');
      return;
    }
    this.salvando = true;
    const codigos = normalizarCodigos(this.form.codigosAdicionais);
    if (this.codigoProduto === null) {
      const produto: ProdutoPayload = {
        nome, unidade_medida: unidade, valor_venda: valorVenda, valor_custo: valorCusto, estoque_atual: estoqueAtual,
        estoque_minimo: estoqueMinimo, ativo: edicao.ativo, ncm: ncm || null,
        detalhes: this.form.detalhes ?? {}, descricao: this.complemento.trim(), codigosAdicionais: codigos
      };
      if (this.modelo && this.assinatura(produto) === this.modelo) {
        this.salvando = false;
        this.toastService.warning('Altere pelo menos um dado do produto antes de cadastrar a cópia.');
        return;
      }
      this.produtoService.cadastrar(produto).subscribe({
        next: codigo => {
          if (!clonar) {
            this.toastService.success('Produto cadastrado. Agora você já pode adicionar imagens.');
            this.router.navigate(['/produtos/codigo', codigo], { replaceUrl: true });
            return;
          }
          this.origem = null;
          this.form = { ...this.form, detalhes: { ...this.form.detalhes }, codigosAdicionais: [] };
          this.modelo = this.assinatura({ ...produto, codigosAdicionais: [] });
          this.ultimo = { codigo, nome };
          this.salvando = false;
          this.toastService.success('Produto cadastrado. Os dados foram copiados para o próximo.');
          this.focarNome();
        },
        error: erro => {
          this.salvando = false;
          this.toastService.error(getHttpErrorMessage(erro, 'Não foi possível cadastrar o produto.'));
        }
      });
      return;
    }
    this.produtoService.salvarFicha(Number(this.form.codigo), codigos, ncm, this.form.detalhes ?? {}, this.complemento, edicao).subscribe({
      next: () => {
        this.carregar();
        this.toastService.success('Ficha do produto atualizada.');
      },
      error: erro => {
        this.salvando = false;
        this.toastService.error(getHttpErrorMessage(erro, 'Não foi possível salvar a ficha do produto.'));
      }
    });
  }

  public limpar(): void {
    this.barras?.limpar();
    this.form = this.formVazio();
    this.complemento = '';
    this.ultimo = null;
    this.origem = null;
    this.modelo = '';
    this.focarNome();
  }

  private assinatura(produto: ProdutoPayload): string {
    const { categoria, marca, fornecedorPrincipal, codigoRef, cest } = produto.detalhes ?? {};
    const detalhes = [categoria, marca, fornecedorPrincipal, codigoRef, cest].map(valor => valor?.trim() || null);
    return JSON.stringify([
      produto.nome.trim(), produto.unidade_medida?.trim(), produto.valor_venda, produto.valor_custo ?? 0,
      produto.estoque_atual, produto.estoque_minimo, produto.ativo ?? true, produto.ncm?.trim() || null,
      detalhes, produto.descricao?.trim() || '', normalizarCodigos(produto.codigosAdicionais)
    ]);
  }

  private focarNome(): void {
    // Aguarda o campo ser reabilitado após a gravação.
    setTimeout(() => this.campoNome?.nativeElement.select());
  }

  public voltar(): void {
    this.navigationHistoryService.navigateBack('/produtos/listar');
  }

  private carregar(): void {
    const codigo = this.origem ?? this.codigoProduto;
    if (!codigo) {
      return;
    }

    this.produtoService.buscarPorCodigo(codigo).pipe(
      finalize(() => this.salvando = false)
    ).subscribe({
      next: (response) => {
        if (Number(response.codigo) !== codigo) {
          this.toastService.error('O código retornado não corresponde ao produto solicitado.');
          return;
        }
        this.complemento = complementoProduto(response.detalhes ?? {}, response.descricao ?? '');
        if (this.origem) {
          this.form = {
            nome: response.nome, unidade_medida: response.unidade_medida, ncm: response.ncm,
            valor_custo: response.valor_custo, valor_venda: response.valor_venda,
            estoque_atual: response.estoque_atual, estoque_minimo: response.estoque_minimo,
            ativo: response.ativo, detalhes: { ...response.detalhes }, descricao: this.complemento,
            codigosAdicionais: []
          };
          this.modelo = this.assinatura(this.form);
          this.focarNome();
          return;
        }
        this.form = { ...response };
        this.estoqueOriginal = response.estoque_atual;
        this.valorVendaOriginal = response.valor_venda;
      },
      error: () => this.toastService.error('Nao foi possivel carregar o produto.')
    });
  }
}
