import { OrdenacaoTabela } from './ordenacao-tabela';

describe('Ordenação de tabelas', () => {
  it('pede uma nova página por clique e respeita a ordem recebida do servidor', () => {
    const recarregar = jasmine.createSpy('recarregar');
    const ordem = new OrdenacaoTabela(recarregar);
    expect(ordem.parametros).toEqual([]);
    ordem.alternar('nome');
    expect(ordem.parametros).toEqual(['nome']);
    const pagina = [{ nome: 'Z' }, { nome: 'A' }];
    expect(ordem.ordenar(pagina)).toBe(pagina);
    ordem.alternar('nome');
    expect(ordem.parametros).toEqual(['-nome']);
    ordem.alternar('valor_venda');
    expect(ordem.parametros).toEqual(['valor_venda']);
    expect(recarregar).toHaveBeenCalledTimes(3);
  });

  it('continua ordenando localmente tabelas sem paginação', () => {
    const ordem = new OrdenacaoTabela();
    ordem.alternar('valor');
    expect(ordem.ordenar([{valor: 10}, {valor: 2}])).toEqual([{valor: 2}, {valor: 10}]);
  });
});
