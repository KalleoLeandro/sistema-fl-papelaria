export interface AgendaEvento {
  tipo: string;
  referenciaId: number;
  empresaId?: number | null;
  titulo: string;
  subtitulo: string;
  dataEvento: string;
  dataFim?: string | null;
  diaInteiro?: boolean | null;
  corGoogle?: string | null;
  concluido: boolean;
}
