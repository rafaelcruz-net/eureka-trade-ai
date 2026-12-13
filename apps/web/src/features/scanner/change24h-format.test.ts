/**
 * @jest-environment node
 */
import { formatChange24h } from '@/features/scanner/change24h-format';

/** 261211-canvas-charts U2, Step 14 (C2; BR1.6; NFR2.1): the percentage of the 24 h change, without floating point. */
describe('formatChange24h', () => {
  it('turns the ratio of 8 decimals into a percentage with two decimals and a comma', () => {
    expect(formatChange24h('0.10000000')).toEqual({ sign: 1, percent: '10,00' });
    expect(formatChange24h('-0.10000000')).toEqual({ sign: -1, percent: '10,00' });
    expect(formatChange24h('1.23456789')).toEqual({ sign: 1, percent: '123,46' });
    expect(formatChange24h('12.5')).toEqual({ sign: 1, percent: '1250,00' });
  });

  it('keeps the sign of a ratio other than zero that shows 0,00% and has no sign only for an exact zero', () => {
    expect(formatChange24h('0.00000001')).toEqual({ sign: 1, percent: '0,00' });
    expect(formatChange24h('-0.00000001')).toEqual({ sign: -1, percent: '0,00' });
    expect(formatChange24h('0.00000000')).toEqual({ sign: 0, percent: '0,00' });
    expect(formatChange24h('-0')).toEqual({ sign: 0, percent: '0,00' });
  });

  it('rounds the one extra time half to even', () => {
    // 0.00125 x 100 = 0.125 -> 0.12 (2 is even); 0.00135 -> 0.135 -> 0.14 (3 is odd goes up).
    expect(formatChange24h('0.00125000')?.percent).toBe('0,12');
    expect(formatChange24h('0.00135000')?.percent).toBe('0,14');
    // Above the half always goes up, and a carry crosses the comma.
    expect(formatChange24h('0.00125001')?.percent).toBe('0,13');
    expect(formatChange24h('0.99999999')?.percent).toBe('100,00');
    expect(formatChange24h('0.09999999')?.percent).toBe('10,00');
  });

  it('refuses a text that is not a decimal', () => {
    expect(formatChange24h('abc')).toBeNull();
    expect(formatChange24h('1e-3')).toBeNull();
    expect(formatChange24h('')).toBeNull();
  });
});
