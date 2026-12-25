import { messages } from '@/lib/i18n/messages';

/**
 * 261221-site-comercial U6 (BR4.4): a ratio of the API ("0.0705", four places) as a percentage with one place, half up,
 * in the format of Brazil ("7,1%"). The arithmetic is on the text, in integers, never in floating point. `parts` is what
 * the ratio counts: when there is some and one place would show zero, the text says "menos de 0,1%".
 */
export function percent(ratio: string | null, parts: number): string {
  if (ratio === null) {
    return messages.percent.noData;
  }
  const match = /^(\d+)(?:\.(\d{1,4}))?$/.exec(ratio);
  if (!match) {
    throw new Error('The ratio is not a decimal with up to four places.');
  }
  const tenThousandths = BigInt(match[1]! + (match[2] ?? '').padEnd(4, '0'));
  const tenths = (tenThousandths + BigInt(5)) / BigInt(10);
  if (tenths === BigInt(0) && parts > 0) {
    return messages.percent.lessThanATenth;
  }
  const whole = (tenths / BigInt(10)).toString().replace(/\B(?=(\d{3})+$)/g, '.');
  return `${whole},${tenths % BigInt(10)}%`;
}
