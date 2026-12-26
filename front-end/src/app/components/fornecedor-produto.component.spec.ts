import { TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { of } from 'rxjs';
import { ProdutoService } from '@services/produto.service';
import { FornecedorProdutoComponent } from './fornecedor-produto.component';

describe('Fornecedor do produto', () => {
  it('lista os nomes, seleciona o fornecedor criado e ignora o cancelamento', () => {
    const open = jasmine.createSpy().and.returnValues(
      { afterClosed: () => of(undefined) },
      { afterClosed: () => of({ nome_fantasia: '', razao_social: 'Novo Ltda' }) });
    TestBed.configureTestingModule({ providers: [
      { provide: ProdutoService, useValue: { opcoes: () => of(['Loja']) } },
      { provide: MatDialog, useValue: { open } }
    ] });
    const fixture = TestBed.createComponent(FornecedorProdutoComponent);
    fixture.componentRef.setInput('valor', 'Antigo');
    fixture.detectChanges();
    const tela = fixture.componentInstance;
    expect(tela.opcoes()).toEqual(['Antigo', 'Loja']);
    tela.cadastrar();
    expect(tela.valor()).toBe('Antigo');
    tela.cadastrar();
    expect(tela.valor()).toBe('Novo Ltda');
    expect(tela.opcoes()).toEqual(['Loja', 'Novo Ltda']);
  });
});
