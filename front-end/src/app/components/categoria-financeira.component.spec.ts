import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { FinanceiroService } from '@services/financeiro.service';
import { CategoriaFinanceiraComponent } from './categoria-financeira.component';

describe('Categorias financeiras', () => {
  for (const tipo of ['PAGAR','RECEBER'] as const) {
    it('seleciona a nova categoria de '+tipo+' sem remover as opções padrão', () => {
      const grupo = tipo === 'PAGAR' ? 'COMPRA_ESTOQUE' : 'OUTRAS_RECEITAS';
      const nova = {codigo:'CAT_1',nome:'Papel',grupo};
      const criarCategoria = jasmine.createSpy().and.returnValue(of(nova));
      TestBed.configureTestingModule({providers:[{provide:FinanceiroService,useValue:{
        criarCategoria, categorias:()=>of({PAGAR:[{codigo:grupo,nome:'Estoque'},{codigo:'RETIRADA',nome:'Retirada'}]})
      }}]});
      const componente = TestBed.createComponent(CategoriaFinanceiraComponent).componentInstance;
      componente.tipo = tipo;
      componente.compra = tipo === 'PAGAR';
      componente.opcoes = [{codigo:grupo,nome:'Padrão'}];
      componente.valor = grupo;
      componente.ngOnInit();
      const selecionar = jasmine.createSpy();
      componente.valorChange.subscribe(selecionar);
      componente.abrir();
      componente.nome = ' Papel ';
      componente.salvar();
      expect(criarCategoria).toHaveBeenCalledWith(tipo,'Papel',grupo);
      expect(selecionar).toHaveBeenCalledWith(nova.codigo);
      expect(componente.opcoes[0].codigo).toBe(grupo);
      expect(componente.opcoes.some(c=>c.codigo==='RETIRADA')).toBeFalse();
      expect(componente.aberto).toBeFalse();
    });
  }
});
