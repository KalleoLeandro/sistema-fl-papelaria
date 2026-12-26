import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { ProdutoService } from '@services/produto.service';
import { OpcaoProdutoComponent } from './opcao-produto.component';

describe('Categoria e marca do produto', () => {
  for (const [tipo, rotulo] of [['categorias', 'Categoria'], ['marcas', 'Marca']] as const) {
    it('inclui e seleciona ' + rotulo, () => {
      const api = {
        opcoes: jasmine.createSpy().and.returnValue(of(['Existente'])),
        criarOpcao: jasmine.createSpy().and.returnValue(of({ nome: 'Nova' }))
      };
      TestBed.configureTestingModule({ providers: [{ provide: ProdutoService, useValue: api }] });
      const fixture = TestBed.createComponent(OpcaoProdutoComponent);
      fixture.componentRef.setInput('tipo', tipo);
      fixture.componentRef.setInput('rotulo', rotulo);
      fixture.componentRef.setInput('valor', 'Legada');
      fixture.detectChanges();
      const tela = fixture.componentInstance;
      expect(tela.opcoes()).toEqual(['Existente', 'Legada']);
      fixture.nativeElement.querySelector('button').click();
      expect(tela.aberto()).toBeTrue();
      tela.nome = ' Nova ';
      tela.salvar();
      expect(api.criarOpcao).toHaveBeenCalledOnceWith(tipo, 'Nova');
      expect(tela.valor()).toBe('Nova');
      expect(tela.opcoes()).toEqual(['Existente', 'Nova']);
      expect(tela.aberto()).toBeFalse();
    });
  }

  it('mantém o nome digitado quando a inclusão falha', () => {
    const api = { opcoes: () => of([]), criarOpcao: () => throwError(() => new Error()) };
    TestBed.configureTestingModule({ providers: [{ provide: ProdutoService, useValue: api }] });
    const fixture = TestBed.createComponent(OpcaoProdutoComponent);
    fixture.componentRef.setInput('tipo', 'marcas');
    fixture.componentRef.setInput('rotulo', 'Marca');
    const tela = fixture.componentInstance;
    tela.abrir();
    tela.nome = 'BIC';
    tela.salvar();
    expect(tela.aberto()).toBeTrue();
    expect(tela.nome).toBe('BIC');
    expect(tela.erro()).toContain('marca');
    expect(tela.salvando()).toBeFalse();
  });
});
