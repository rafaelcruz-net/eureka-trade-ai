import { percent } from '@/lib/percent';

// 261221-site-comercial U6 (BR4.4).
describe('a ratio as a percentage', () => {
  it.each([
    ['0.0705', 85, '7,1%'],
    ['0.0704', 85, '7,0%'],
    ['0.0425', 4, '4,3%'],
    ['1.2000', 6, '120,0%'],
    ['0.9995', 1, '100,0%'],
    ['12.3456', 9, '1.234,6%'],
    ['1', 1, '100,0%'],
    ['0.0005', 1, '0,1%'],
    ['0.0004', 1, 'menos de 0,1%'],
    ['0.0002', 1, 'menos de 0,1%'],
    ['0.0000', 1, 'menos de 0,1%'],
    ['0.0000', 0, '0,0%'],
  ])('%s with %i requests is %s', (ratio, parts, shown) => {
    expect(percent(ratio, parts)).toBe(shown);
  });

  it('without a ratio there is no number', () => {
    expect(percent(null, 0)).toBe('sem dados');
    expect(percent(null, 3)).toBe('sem dados');
  });

  it('refuses a text that is not an exact decimal', () => {
    expect(() => percent('7e-2', 1)).toThrow();
    expect(() => percent('-0.1', 1)).toThrow();
  });
});
