export interface Produto {
  id: number;
  codigo?: string | null;
  nome: string;
  descricao?: string | null;
  unidade_medida: string;
  valor_venda: number;
  estoque_atual: number;
  estoque_minimo: number;
  ativo: boolean;
  imagem_exibicao_id?: string | null;
  criado_em?: string;
  atualizado_em?: string;
}
