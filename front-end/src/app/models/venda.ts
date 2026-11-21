import { OrcamentoItem } from './orcamento';

export interface PagamentoVenda {
  data_pagamento?: string | null;
  forma_pagamento?: string | null;
  valor_pago: number;
  troco?: number;
  observacoes?: string | null;
}

export interface Venda {
  id_ordem_servico?:number|null;
  id: number;
  codigo?: string | null;
  id_orcamento?: number | null;
  origem_tipo: string;
  cliente_nome: string;
  cliente_documento?: string | null;
  status: string;
  data_venda: string;
  forma_pagamento?: string | null;
  subtotal: number;
  total_desconto: number;
  total_acrescimo: number;
  total_geral: number;
  observacoes?: string | null;
  criado_em?: string;
  atualizado_em?: string;
  itens: OrcamentoItem[];
  pagamentos?: PagamentoVenda[];
}
