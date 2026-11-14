import { documentoFornecedorValido } from './documento-fornecedor.util';
describe('Documento de fornecedor', () => {
 it('aceita CPF valido e rejeita digitos incorretos', () => {
  expect(documentoFornecedorValido('529.982.247-25','f')).toBeTrue();
  expect(documentoFornecedorValido('529.982.247-24','f')).toBeFalse();
 });
 it('aceita CNPJ numerico formatado', () => expect(documentoFornecedorValido('11.222.333/0001-81','j')).toBeTrue());
 it('preserva e valida letras de CNPJ', () => {
  expect(documentoFornecedorValido('12.abc.345/01de-35','j')).toBeTrue();
  expect(documentoFornecedorValido('12ABC34501DE34','j')).toBeFalse();
 });
 it('rejeita caracteres extras e documento de outro tipo', () => {
  expect(documentoFornecedorValido('!11222333000181','j')).toBeFalse();
  expect(documentoFornecedorValido('11222333000181','f')).toBeFalse();
  expect(documentoFornecedorValido('00000000000000','j')).toBeFalse();
 });
});
