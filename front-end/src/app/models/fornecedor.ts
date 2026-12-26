export interface Fornecedor {
  id?: number;
  tipo_pessoa: string;
  documento?: string | null;
  nome_fantasia: string;
  razao_social: string;
  inscricao_estadual: string;
  inscricao_municipal: string;
  cep: string;
  endereco: string;
  numero: string;
  complemento: string;
  bairro: string;
  cidade: string;
  uf: string;
  telefone: string;
  celular: string;
  email: string;
  contato: string;
  criado_em?: string;
  atualizado_em?: string;
}
export interface ListaFornecedores { lista: Fornecedor[]; total: number; }
