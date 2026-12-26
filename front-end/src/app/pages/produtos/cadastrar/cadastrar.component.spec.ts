import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { ProdutoService } from '@services/produto.service';
import { ToastService } from '@services/toast.service';
import { CadastrarComponent } from './cadastrar.component';

describe('Cadastro e edição do produto', () => {
  it('cadastra direto no catálogo com o estoque prévio e abre a ficha criada', () => {
    const api = { cadastrar: jasmine.createSpy().and.returnValue(of(1014)), salvarFicha: jasmine.createSpy() };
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
    tela.salvar();
    expect(api.cadastrar).not.toHaveBeenCalled();
    tela.form.nome = 'Caneta';
    tela.salvar();
    expect(api.cadastrar).not.toHaveBeenCalled();
    Object.assign(tela.form, { nome: ' Caneta ', estoque_atual: 12, valor_custo: 2.5, valor_venda: 5,
      detalhes: { categoria: 'PAPELARIA', marca: 'BIC' } });
    tela.salvar();
    tela.salvar();
    expect(api.cadastrar).toHaveBeenCalledOnceWith(jasmine.objectContaining({
      nome: 'Caneta', estoque_atual: 12, valor_custo: 2.5, valor_venda: 5, detalhes: { categoria: 'PAPELARIA', marca: 'BIC' }
    }));
    expect(api.salvarFicha).not.toHaveBeenCalled();
    expect(router.navigate).toHaveBeenCalledWith(['/produtos/codigo', 1014], { replaceUrl: true });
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
