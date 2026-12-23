import { Produto, produtosPorCodigo } from './produto';

describe('Identificação do produto no catálogo', () => {
  const produto = (codigo: string, ...codigosAdicionais: string[]): Produto => ({
    codigo, codigosAdicionais, nome: 'Cabo', unidade_medida: 'UN',
    valor_venda: 10, estoque_atual: 1, estoque_minimo: 0, ativo: true
  });
  const cabo = produto('001013', '7891234567895', 'A01');
  const outro = produto('000007', '07891234567895');

  it('aceita código interno com ou sem zeros e os códigos vinculados', () => {
    for (const termo of ['1013', '001013', 'A01', '7891234567895']) {
      expect(produtosPorCodigo([cabo], termo)).toEqual([cabo]);
    }
  });

  it('mantém as duas opções quando o GTIN é compartilhado', () => {
    expect(produtosPorCodigo([cabo, outro], '7891234567895')).toEqual([cabo, outro]);
  });

  it('mantém todas as opções quando o código interno coincide com outro vínculo', () => {
    const terceiro = produto('000008', '001013');
    expect(produtosPorCodigo([cabo, terceiro], '001013')).toEqual([cabo, terceiro]);
  });
});
