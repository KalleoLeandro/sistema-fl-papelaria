import { codigoDoCliente } from './cliente';

describe('Código', () => {
  it('exibe o código do cadastro sem alterar a identificação da empresa na busca', () => {
    const empresa = { id: -37, nome: 'Empresa', documento: '' };
    expect(codigoDoCliente(empresa)).toBe(37);
    expect(empresa.id).toBe(-37);
    expect(codigoDoCliente({ ...empresa, id: 82 })).toBe(82);
  });
});
