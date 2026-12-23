import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { NavigationHistoryService } from '@services/navigation-history.service';
import { ProdutoService } from '@services/produto.service';
import { ToastService } from '@services/toast.service';
import { CadastrarComponent } from './cadastrar.component';

describe('Edição do produto', () => {
  it('envia o novo preço e o saldo original na mesma ficha do produto', () => {
    const produto = { codigo: '001013', nome: 'Caneta', unidade_medida: 'UN', valor_venda: 5,
      estoque_atual: 12, estoque_minimo: 2, ativo: true, codigosAdicionais: ['ABC'] };
    const api = {
      buscarPorCodigo: jasmine.createSpy().and.returnValues(of(produto), of({ ...produto, valor_venda: 8, estoque_atual: 11 })),
      salvarFicha: jasmine.createSpy().and.returnValue(of(undefined))
    };
    TestBed.configureTestingModule({ providers: [
      { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({codigo: '001013'}) } } },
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
