export interface DetalhesProduto {
  categoria?: string | null;
  marca?: string | null;
  fornecedorPrincipal?: string | null;
  codigoRef?: string | null;
  cest?: string | null;
}

export function descricaoProduto(dados: DetalhesProduto = {}, complemento = '', fornecedor = ''): string {
  const linhas = [
    ['Categoria', dados.categoria],
    ['Marca', dados.marca],
    ['Fornecedor Principal', dados.fornecedorPrincipal?.trim() || fornecedor],
    ['Código Ref.', dados.codigoRef],
    ['CEST', dados.cest]
  ].filter(([, valor]) => valor?.trim()).map(([nome, valor]) => nome + ': ' + valor?.trim());
  return [...linhas, complemento.trim()].filter(Boolean).join('\n');
}

export function complementoProduto(dados: DetalhesProduto, descricao: string): string {
  const cabecalho = descricaoProduto(dados);
  if (cabecalho === descricao) return '';
  return cabecalho && descricao.startsWith(cabecalho + '\n') ? descricao.slice(cabecalho.length + 1) : descricao;
}

export function cestValido(dados?: DetalhesProduto): boolean {
  return !dados?.cest || /^[0-9]{6,7}$/.test(dados.cest);
}
