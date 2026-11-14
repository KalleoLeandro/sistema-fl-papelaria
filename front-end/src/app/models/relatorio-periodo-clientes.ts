export interface RegistroRelatorioCliente {
  id: number;
  data_inicio: string | Date | null;
  data_fim: string | Date | null;
  tipo_atendimento?: string;
  status_atendimento?: number;
  executores?: string;
  descricao?: string;
  observacoes?: string;
  motivo_cancelamento?: string;
  solicitante?: string;
  valor_servico?: number;
  tipo_servico?: string;
  equipamento?: string;
  setor?: string;
  forma_pagamento?: string;
  deslocamento?: string;
  valor_deslocamento?: number;
  total?: number;
}

export interface RelatorioPeriodoClientes {
  atendimentos: RegistroRelatorioCliente[];
  manutencoes: RegistroRelatorioCliente[];
  ordensServico: RegistroRelatorioCliente[];
}
