import { agendamentoEmAtraso } from './agendamento-atraso.util';

describe('agendamentoEmAtraso', () => {
  it('considera o dia seguinte no fuso da agenda, inclusive na virada do mes', () => {
    const data = '2026-11-30T08:00:00';
    expect(agendamentoEmAtraso(data, false, new Date('2026-12-01T02:59:59Z'))).toBeFalse();
    expect(agendamentoEmAtraso(data, false, new Date('2026-12-01T03:00:00Z'))).toBeTrue();
  });

  it('mantem agendamentos concluidos, futuros ou sem data fora do atraso', () => {
    const agora = new Date('2026-12-01T03:00:00Z');
    expect(agendamentoEmAtraso('2026-11-30T08:00:00', true, agora)).toBeFalse();
    expect(agendamentoEmAtraso('2026-12-02T08:00:00', false, agora)).toBeFalse();
    expect(agendamentoEmAtraso(undefined, false, agora)).toBeFalse();
  });
});
