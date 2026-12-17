/**
 * 261211-canvas-charts U2 (C2; BR1.6; NFR2.1): the percentage of the 24 h change, built from the ratio of 8 decimals
 * that arrives as text, WITHOUT floating point: the decimal point moves two places (x 100) and ONE more rounding, half
 * to even, keeps two decimals. The sign comes from the ratio itself, so a ratio other than zero that shows 0,00% keeps
 * its arrow and color; only a ratio exactly zero has no sign.
 */
export type Change24hFormat = {
  /** 1 for a ratio above zero, -1 below, 0 exactly zero. */
  sign: 1 | -1 | 0;
  /** The magnitude of the percentage, two decimals, comma as the separator (pt-BR), for example `10,00`. */
  percent: string;
};

const DECIMAL = /^(-?)(\d+)(?:\.(\d+))?$/;

/** Adds one to a string of digits, carrying to the left (`"0999"` gives `"1000"`). */
function increment(digits: string): string {
  const chars = digits.split('');
  for (let index = chars.length - 1; index >= 0; index--) {
    if (chars[index] === '9') {
      chars[index] = '0';
    } else {
      chars[index] = String.fromCharCode((chars[index] as string).charCodeAt(0) + 1);
      return chars.join('');
    }
  }
  return `1${chars.join('')}`;
}

/**
 * The format of a ratio such as `0.10000000` (10,00%); null when the text is not a decimal. 261216-web-canvas-fidelity
 * U2 (BR2.12; boards Main and Scanner): `places` is the number of decimals of the percentage, 2 by default; the
 * dashboard and the scanner write one, as the boards ("▲ 12,4%").
 */
export function formatChange24h(ratio: string, places: 1 | 2 = 2): Change24hFormat | null {
  const match = DECIMAL.exec(ratio.trim());
  if (!match) {
    return null;
  }
  const negative = match[1] === '-';
  const integer = match[2] as string;
  const fraction = match[3] ?? '';
  // x 100: the first two fraction digits join the integer part.
  const shifted = fraction.padEnd(2, '0');
  const whole = integer + shifted.slice(0, 2);
  const rest = fraction.slice(2);
  // Round the rest to `places` decimals, half to even.
  const kept = rest.padEnd(places, '0').slice(0, places);
  const dropped = rest.slice(places);
  let digits = whole + kept;
  const first = dropped.charAt(0);
  const tail = dropped.slice(1);
  const lastKept = Number(digits.charAt(digits.length - 1));
  const roundUp =
    first > '5' ||
    (first === '5' && /[1-9]/.test(tail)) ||
    (first === '5' && !/[1-9]/.test(tail) && lastKept % 2 === 1);
  if (roundUp) {
    digits = increment(digits);
  }
  const integerPart = digits.slice(0, -places).replace(/^0+(?=\d)/, '');
  const percent = `${integerPart === '' ? '0' : integerPart},${digits.slice(-places)}`;
  const zero = !/[1-9]/.test(integer + fraction);
  return { sign: zero ? 0 : negative ? -1 : 1, percent };
}
