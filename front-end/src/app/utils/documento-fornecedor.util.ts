import { documentoValido } from './cpf-cnpj-validator.util';
export function documentoFornecedorValido(valor: unknown, tipo: string): boolean {
  const doc = String(valor ?? '').toUpperCase().replace(/[. /-]/g, '');
  if (tipo === 'f') return /^[0-9]{11}$/.test(doc) && documentoValido(doc, 'f');
  if (tipo !== 'j' || !/^[A-Z0-9]{12}[0-9]{2}$/.test(doc) || /^(.)\1+$/.test(doc)) return false;
  for (let tamanho = 12; tamanho <= 13; tamanho++) {
    let soma = 0, peso = tamanho - 7;
    for (let i = 0; i < tamanho; i++) {
      soma += (doc.charCodeAt(i) - 48) * peso--;
      if (peso < 2) peso = 9;
    }
    const resto = soma % 11;
    if ((resto < 2 ? 0 : 11 - resto) !== Number(doc[tamanho])) return false;
  }
  return true;
}
