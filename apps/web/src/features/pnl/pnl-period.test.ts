import {
  comparable,
  currentWindow,
  periodAddress,
  periodFromAddress,
  previousWindow,
} from '@/features/pnl/pnl-period';

/** 261216-web-canvas-fidelity U3, Step 20 (BR3.4; C2): the periods of /pnl and their windows, pure. */
const NOW = new Date('2026-10-28T15:00:00Z');
const ZONE = 'America/Sao_Paulo';

describe('the periods of the P&L PAPER', () => {
  it('reads and writes the address, the old "intervalo" and an unknown value being Tudo', () => {
    expect(periodFromAddress('hoje')).toBe('TODAY');
    expect(periodFromAddress('7d')).toBe('LAST_7');
    expect(periodFromAddress('30d')).toBe('LAST_30');
    expect(periodFromAddress('intervalo')).toBe('ALL');
    expect(periodFromAddress(null)).toBe('ALL');
    expect(periodAddress('LAST_7')).toBe('7d');
    expect(periodAddress('ALL')).toBeNull();
  });

  it('compares only Hoje and 7 dias', () => {
    expect(comparable('TODAY')).toBe(true);
    expect(comparable('LAST_7')).toBe(true);
    expect(comparable('LAST_30')).toBe(false);
    expect(comparable('ALL')).toBe(false);
    expect(previousWindow('LAST_30', ZONE, NOW)).toBeNull();
    expect(previousWindow('ALL', ZONE, NOW)).toBeNull();
  });

  it('has no window in Tudo and the hours back from now in 7 and 30 dias', () => {
    expect(currentWindow('ALL', ZONE, NOW)).toBeNull();
    expect(currentWindow('LAST_7', ZONE, NOW)).toEqual({
      from: '2026-10-21T15:00:00.000Z',
      to: '2026-10-28T15:00:00.000Z',
    });
    expect(currentWindow('LAST_30', ZONE, NOW)).toEqual({
      from: '2026-09-28T15:00:00.000Z',
      to: '2026-10-28T15:00:00.000Z',
    });
  });

  it('compares Hoje with the same stretch of yesterday, from the midnight of the zone', () => {
    expect(currentWindow('TODAY', ZONE, NOW)).toEqual({
      from: '2026-10-28T03:00:00.000Z',
      to: '2026-10-28T15:00:00.000Z',
    });
    expect(previousWindow('TODAY', ZONE, NOW)).toEqual({
      from: '2026-10-27T03:00:00Z',
      to: '2026-10-27T15:00:00.000Z',
    });
  });

  it('gives the previous window of Hoje 25 hours on the day after the end of the daylight saving time', () => {
    // 2026-11-02 10:00 in New York (EST); 2026-11-01 had 25 hours.
    const now = new Date('2026-11-02T15:00:00Z');
    const previous = previousWindow('TODAY', 'America/New_York', now);

    expect(previous).toEqual({ from: '2026-11-01T04:00:00Z', to: '2026-11-01T15:00:00.000Z' });
    expect(Date.parse(previous!.to) - Date.parse(previous!.from)).toBe(11 * 3_600_000);
  });

  it('never sends an empty window at the very instant of midnight', () => {
    const midnight = new Date('2026-10-28T03:00:00Z');
    const current = currentWindow('TODAY', ZONE, midnight)!;
    const previous = previousWindow('TODAY', ZONE, midnight)!;

    expect(Date.parse(current.to)).toBeGreaterThan(Date.parse(current.from));
    expect(Date.parse(previous.to)).toBeGreaterThan(Date.parse(previous.from));
  });
});
