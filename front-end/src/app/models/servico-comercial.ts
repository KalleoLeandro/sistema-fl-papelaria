export interface ServicoComercial {
  codigo: string;
  nome: string;
  descricao?: string | null;
  valor_padrao: number;
  ativo: boolean;
  criado_em?: string;
  atualizado_em?: string;
}
