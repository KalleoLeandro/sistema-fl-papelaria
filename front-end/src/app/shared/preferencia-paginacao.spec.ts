import { PreferenciaPaginacao } from './preferencia-paginacao';

describe('PreferenciaPaginacao', () => {
  it('restaura por usuário e tela, respeitando um limite válido da URL', () => {
    const dados = new Map<string, string>();
    let usuario = 'Ana';
    spyOn(Storage.prototype, 'getItem').and.callFake((chave: string) =>
      chave === 'userName' ? usuario : dados.get(chave) ?? null);
    spyOn(Storage.prototype, 'setItem').and.callFake((chave: string, valor: string) => {
      dados.set(chave, valor);
    });

    new PreferenciaPaginacao('vendas').salvar(50);
    const vendas = new PreferenciaPaginacao('vendas');
    expect(vendas.ler()).toBe(50);
    expect(vendas.ler('25')).toBe(25);
    expect(vendas.ler('99')).toBe(50);
    expect(new PreferenciaPaginacao('compras', 25).ler()).toBe(25);
    usuario = 'Maria';
    expect(vendas.ler()).toBe(10);
  });

  it('mantém o padrão quando o armazenamento está indisponível', () => {
    spyOn(Storage.prototype, 'getItem').and.throwError('bloqueado');
    const tela = new PreferenciaPaginacao('produtos');
    expect(() => tela.salvar(25)).not.toThrow();
    expect(tela.ler()).toBe(10);
  });
});
