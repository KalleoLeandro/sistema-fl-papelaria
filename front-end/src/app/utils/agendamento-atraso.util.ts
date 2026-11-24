const diaDaAgenda = new Intl.DateTimeFormat('sv-SE', {
  timeZone: 'America/Sao_Paulo',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit'
});

export function agendamentoEmAtraso(dataAgendamento: string | null | undefined, concluido: boolean, agora = new Date()): boolean {
  return !concluido && !!dataAgendamento && dataAgendamento.slice(0, 10) < diaDaAgenda.format(agora);
}
