import { formatDecimal } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';

const text = messages.scanner;
const DECIMAL = /^(-?)(\d+)(?:\.(\d+))?$/;

/**
 * 261216-web-canvas-fidelity U2 (BR2.12; board Scanner): a price in US$ with every digit of the source, never rounded:
 * "0.004812" → "US$ 0,004812". The exact decimal text of the API, only rewritten (no JavaScript number).
 */
export function formatUsdPrice(value: string): string {
  return text.usd(formatDecimal(value));
}

/**
 * 261216-web-canvas-fidelity U2 (BR2.12; board Scanner): an amount in US$ with three significant digits and the
 * abbreviation of the board, cut toward zero, never rounded: 1210000 → "US$ 1,21 mi", 84200 → "US$ 84,2 mil", 412000
 * → "US$ 412 mil". Under one thousand, the amount with two places ("US$ 950,00"). By string manipulation only.
 */
export function formatUsdCompact(value: string): string {
  const match = DECIMAL.exec(value.trim());
  if (!match) {
    throw new Error('Not a decimal string');
  }
  const sign = match[1] === '-' ? '−' : '';
  const integer = (match[2] as string).replace(/^0+(?=\d)/, '');
  const fraction = match[3] ?? '';
  if (integer.length <= 3) {
    return `${sign}${text.usd(`${integer},${fraction.slice(0, 2).padEnd(2, '0')}`)}`;
  }
  const groups = Math.min(3, Math.floor((integer.length - 1) / 3));
  const units = [text.compactUnits.thousand, text.compactUnits.million, text.compactUnits.billion];
  const lead = integer.length - groups * 3;
  const whole = integer.slice(0, lead).replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  const decimals = lead < 3 ? integer.slice(lead, 3) : '';
  const number = decimals ? `${whole},${decimals}` : whole;
  return `${sign}${text.usd(`${number} ${units[groups - 1]}`)}`;
}
