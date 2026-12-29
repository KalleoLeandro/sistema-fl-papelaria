import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute } from '@angular/router';
import { MAT_DIALOG_DATA, MatDialog, MatDialogRef } from '@angular/material/dialog';
import { Subject, of } from 'rxjs';
import { CadastroCriado, CadastroRapidoComponent } from './cadastro-rapido.component';
import { OrcamentoComponent } from './orcamento.component';

describe('Cadastro durante a venda ou orçamento', () => {
  for (const tipo of ['PRODUTO', 'SERVICO'] as const) {
    it('seleciona ' + tipo + ' sem incluir no carrinho até confirmação', () => {
      const retorno = new Subject<CadastroCriado>();
      TestBed.configureTestingModule({ providers: [
        provideHttpClient(), provideHttpClientTesting(),
        { provide: ActivatedRoute, useValue: {} },
        { provide: MatDialog, useValue: { open: (_: unknown, config: {data: {item?: {quantidade: number}}}) => {
          if (!config.data.item) return {afterClosed: () => retorno};
          config.data.item.quantidade = 2;
          return {afterClosed: () => of(true)};
        } } },
        { provide: MAT_DIALOG_DATA, useValue: {tipo, pesquisa: 'Papel'} },
        { provide: MatDialogRef, useValue: {close: (item: CadastroCriado) => retorno.next(item)} }
      ] });
      const tela = TestBed.runInInjectionContext(() => new OrcamentoComponent());
      tela.modoPdv = tipo === 'PRODUTO';
      tela.selecionarResultadoCatalogo({tipo_item: 'SERVICO', codigo:'000001', nome:'Papel', valor:10});

      tela.cadastrarItem(tipo);
      const cadastro = TestBed.runInInjectionContext(() => new CadastroRapidoComponent());
      cadastro.valor = 15;
      cadastro.estoque = 3;
      cadastro.salvar();
      cadastro.salvar();
      const http = TestBed.inject(HttpTestingController);
      const caminho = tipo === 'PRODUTO' ? '/produtos/cadastrar' : '/servicos/cadastrar';
      http.expectOne(req => req.method === 'POST' && req.url.endsWith(caminho)).flush(12);
      http.verify();
      expect(tela.itens.length).toBe(1);
      expect(tela.catalogoPesquisa).toBe('Papel');
      expect(tela.resultadosCatalogo.length).toBe(1);
      const item = tela.resultadosCatalogo[0];
      expect(item.codigo).toBe('000012');
      expect(item.tipo_item).toBe(tipo);
      tela.selecionarResultadoCatalogo(item);
      expect(tela.itens[1].valor_total).toBe(30);
    });
  }
});
