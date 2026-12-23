import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ProdutoService } from '@services/produto.service';
import { complementoProduto, descricaoProduto } from '@models/detalhes-produto';
import { DetalhesProdutoComponent } from './detalhes-produto.component';

describe('Detalhes do produto', () => {
  it('gera uma prévia com o fornecedor da compra e permite substituí-lo', () => {
    TestBed.configureTestingModule({
      providers: [{ provide: ProdutoService, useValue: { categorias: () => of(['INFORMÁTICA']) } }]
    });
    const fixture = TestBed.createComponent(DetalhesProdutoComponent);
    fixture.componentRef.setInput('fornecedor', 'INOVA ATACADISTA');
    fixture.componentRef.setInput('dados', { categoria: 'INFORMÁTICA', marca: 'KAPBOM', cest: '2111000' });
    fixture.detectChanges();
    const previa = fixture.nativeElement.querySelector('.descricao');
    expect(previa.textContent).toContain('Categoria: INFORMÁTICA\nMarca: KAPBOM\nFornecedor Principal: INOVA ATACADISTA\nCEST: 2111000');
    fixture.componentInstance.alterar('fornecedorPrincipal', 'Outro');
    fixture.detectChanges();
    expect(previa.textContent).toContain('Fornecedor Principal: Outro');
    expect(previa.textContent).not.toContain('INOVA ATACADISTA');
  });

  it('preserva avisos legados ao editar sem duplicar os campos', () => {
    const dados = { categoria: 'PAPELARIA', codigoRef: '001234', cest: '105700' };
    const aviso = 'Código de barras repetido no legado: 7894494775239';
    const original = descricaoProduto(dados, aviso);
    expect(complementoProduto(dados, original)).toBe(aviso);
    expect(descricaoProduto(dados, complementoProduto(dados, original))).toBe(original);
    expect(descricaoProduto({}, 'Descrição livre')).toBe('Descrição livre');
  });
});
