export interface Agendamento {
  id: number;
  titulo: string;
  tipo_tarefa: string;
  data_agendamento: string;
  data_fim?: string;
  fuso_horario?: string;
  dia_inteiro?: boolean;
  local_evento?: string;
  sincronizacao_pendente?: boolean;
  detalhes: string;
  concluido: boolean;
}
