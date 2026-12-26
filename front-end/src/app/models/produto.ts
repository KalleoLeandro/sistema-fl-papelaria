import { DetalhesProduto } from '@models/detalhes-produto';
export interface Produto {
  ncm?: string | null;
  detalhes?: DetalhesProduto;
  codigosAdicionais?: string[];
  codigoEncontrado?: string;
  codigo: string;
  nome: string;
  descricao?: string | null;
  unidade_medida: string;
  valor_venda: number;
  valor_custo?: number | null;
  estoque_atual: number;
  estoque_minimo: number;
  ativo: boolean;
  imagem_exibicao_id?: string | null;
  criado_em?: string;
  atualizado_em?: string;
}

function normalizarBarras(valor: string): string {
  return /^(?:[0-9]{8}|[0-9]{12,14})$/.test(valor) ? valor.padStart(14, '0') : valor.toLowerCase();
}

export function produtosPorCodigo(produtos: Produto[], termo: string): Produto[] {
  const barras = normalizarBarras(termo);
  const interno = /^[0-9]{1,10}$/.test(termo) ? Number(termo) : null;
  return produtos.filter(p => Number(p.codigo) === interno
    || p.codigosAdicionais?.some(c => normalizarBarras(c) === barras));
}
