import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { ProdutoService } from '@services/produto.service';
import { ToastService } from '@services/toast.service';
import { CadastrarComponent } from './cadastrar.component';

describe('Cadastro e edição do produto', () => {
  it('cadastra direto no catálogo com o estoque prévio e copia os dados para o próximo', () => {
    const api = { cadastrar: jasmine.createSpy().and.returnValues(of(1014), of(1015), of(1016)), salvarFicha: jasmine.createSpy() };
    const router = { navigate: jasmine.createSpy() };
    TestBed.configureTestingModule({ providers: [
      { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({}) } } },
      { provide: Router, useValue: router },
      { provide: NavigationHistoryService, useValue: {} },
      { provide: ProdutoService, useValue: api },
      { provide: ToastService, useValue: { success: jasmine.createSpy(), warning: jasmine.createSpy() } }
    ] });
    const tela = TestBed.runInInjectionContext(() => new CadastrarComponent());
    tela.ngOnInit();
    tela.salvar(true);
    expect(api.cadastrar).not.toHaveBeenCalled();
    tela.form.nome = 'Caneta';
    tela.salvar(true);
    expect(api.cadastrar).not.toHaveBeenCalled();
    Object.assign(tela.form, { nome: ' Caneta ', estoque_atual: 12, valor_custo: 2.5, valor_venda: 5,
      codigosAdicionais: ['789'],
      detalhes: { categoria: 'PAPELARIA', marca: 'BIC' } });
    tela.salvar(true);
    tela.salvar(true);
    expect(api.cadastrar).toHaveBeenCalledOnceWith(jasmine.objectContaining({
      nome: 'Caneta', estoque_atual: 12, valor_custo: 2.5, valor_venda: 5, detalhes: { categoria: 'PAPELARIA', marca: 'BIC' }
    }));
    expect(api.salvarFicha).not.toHaveBeenCalled();
    expect(tela.ultimo).toEqual({ codigo: 1014, nome: 'Caneta' });
    expect(tela.form.valor_custo).toBe(2.5);
    expect(tela.form.codigosAdicionais).toEqual([]);

    // Espaços e campos esvaziados não contam como alteração.
    tela.form.nome = 'Caneta  ';
    tela.form.detalhes = { ...tela.form.detalhes, cest: '' };
    tela.salvar(true);
    expect(api.cadastrar).toHaveBeenCalledTimes(1);
    expect(tela.salvando).toBeFalse();

    tela.form.detalhes = { categoria: 'PAPELARIA', marca: 'PILOT' };
    tela.salvar(true);
    expect(api.cadastrar).toHaveBeenCalledTimes(2);
    expect(tela.ultimo?.codigo).toBe(1015);
    expect(router.navigate).not.toHaveBeenCalled();
    tela.salvar();
    expect(api.cadastrar).toHaveBeenCalledTimes(2);
    tela.form.nome = 'Lápis';
    tela.salvar();
    expect(router.navigate).toHaveBeenCalledWith(['/produtos/codigo', 1016], { replaceUrl: true });
    tela.limpar();
    expect(tela.ultimo).toBeNull();
    expect(tela.form.nome).toBe('');
  });

  it('envia o novo preço e o saldo original na mesma ficha do produto', () => {
    const produto = { codigo: '001013', nome: 'Caneta', unidade_medida: 'UN', valor_venda: 5,
      estoque_atual: 12, estoque_minimo: 2, ativo: true, codigosAdicionais: ['ABC'] };
    const api = {
      buscarPorCodigo: jasmine.createSpy().and.returnValues(of(produto), of({ ...produto, valor_venda: 8, estoque_atual: 11 })),
      salvarFicha: jasmine.createSpy().and.returnValue(of(undefined))
    };
    TestBed.configureTestingModule({ providers: [
      { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({codigo: '001013'}) } } },
      { provide: Router, useValue: {} },
      { provide: NavigationHistoryService, useValue: {} },
      { provide: ProdutoService, useValue: api },
      { provide: ToastService, useValue: { success: jasmine.createSpy() } }
    ] });
    const tela = TestBed.runInInjectionContext(() => new CadastrarComponent());
    tela.ngOnInit();
    tela.form.valor_venda = 8;
    tela.salvar();
    expect(api.salvarFicha).toHaveBeenCalledWith(1013, ['ABC'], '', {}, '', jasmine.objectContaining({
      valorVenda: 8, valorVendaOriginal: 5, estoqueOriginal: 12, estoqueAtual: 12
    }));
    expect(tela.form.estoque_atual).toBe(11);
    expect(tela.salvando).toBeFalse();
  });
});
