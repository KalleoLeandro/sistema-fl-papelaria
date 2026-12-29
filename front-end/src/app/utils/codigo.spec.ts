import { formatarCodigo } from './codigo';

describe('Código interno', () => {
  it('completa apenas os números curtos, sem truncar ou preencher campos vazios', () => {
    expect([1, '000002', 1234567, 'OS-12', null, undefined].map(formatarCodigo))
      .toEqual(['000001', '000002', '1234567', 'OS-12', '', '']);
  });
});
