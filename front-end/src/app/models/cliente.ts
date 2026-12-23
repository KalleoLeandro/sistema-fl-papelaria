export interface Cliente {
  id: number;
  nome: string;
  razao_social?: string | null;
  ie?: string | null;
  documento: string;
  cep?: string | null;
  endereco?: string | null;
  numero?: number | null;
  complemento?: string | null;
  bairro?: string | null;
  cidade?: string | null;
  uf?: string | null;
  telefone?: string | null;
  celular?: string | null;
  email?: string | null;
  contato?: string | null;
  criado_em?: string;
  atualizado_em?: string;
}

// A busca unificada usa o sinal negativo para identificar empresas.
export function codigoDoCliente(cliente: Cliente): number {
  return Math.abs(cliente.id);
}
