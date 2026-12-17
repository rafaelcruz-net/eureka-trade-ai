import { formatUsdCompact, formatUsdPrice } from '@/features/scanner/market-format';

/**
 * 261216-web-canvas-fidelity U2 (BR2.12; board Scanner): the money of the scanner in US$, by string manipulation only
 * (never a JavaScript number), cut toward zero and never rounded.
 */
describe('formatUsdPrice', () => {
  it('writes every digit of the source with "US$"', () => {
    expect(formatUsdPrice('0.004812')).toBe('US$ 0,004812');
    expect(formatUsdPrice('1234.5')).toBe('US$ 1.234,5');
  });
});

describe('formatUsdCompact', () => {
  it('abbreviates thousands, millions and billions with three significant digits, as the board', () => {
    expect(formatUsdCompact('84200')).toBe('US$ 84,2 mil');
    expect(formatUsdCompact('412000')).toBe('US$ 412 mil');
    expect(formatUsdCompact('1210000')).toBe('US$ 1,21 mi');
    expect(formatUsdCompact('3400000')).toBe('US$ 3,40 mi');
    expect(formatUsdCompact('2070000000')).toBe('US$ 2,07 bi');
  });

  it('cuts toward zero and never rounds', () => {
    expect(formatUsdCompact('84299.99')).toBe('US$ 84,2 mil');
    expect(formatUsdCompact('1219999')).toBe('US$ 1,21 mi');
  });

  it('writes an amount under one thousand with two places, cut', () => {
    expect(formatUsdCompact('950')).toBe('US$ 950,00');
    expect(formatUsdCompact('12.349')).toBe('US$ 12,34');
    expect(formatUsdCompact('0')).toBe('US$ 0,00');
  });

  it('keeps the grouping above the billions and the sign of a negative amount', () => {
    expect(formatUsdCompact('1234000000000')).toBe('US$ 1.234 bi');
    expect(formatUsdCompact('-84200')).toBe('−US$ 84,2 mil');
  });

  it('refuses a text that is not a decimal', () => {
    expect(() => formatUsdCompact('1e6')).toThrow('Not a decimal string');
    expect(() => formatUsdCompact('abc')).toThrow('Not a decimal string');
  });
});
