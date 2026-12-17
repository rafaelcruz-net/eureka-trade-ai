import type { ScannerRow } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { Change24hCell } from '@/features/scanner/Change24hCell';
import { formatUsdPrice } from '@/features/scanner/market-format';

const text = messages.scanner;

/**
 * 261211-canvas-charts U3 (BR5.2; AC3.2.3): the top of the token detail, the current price and the 24 h change of the
 * line already loaded by the scanner, without any read of its own. It follows the refresh of 15 s of the list; when
 * the token is no longer in the list loaded it shows "desconhecido", never an old value as the current one.
 *
 * 261216-web-canvas-fidelity U2 (BR2.12; board Scanner): the price of 30 px 700 with "US$" and the change in mono 13 500
 * on the same line ("▲ 12,4%"); the names of the two values stay for screen readers. The test ids of today stay.
 */
export function TokenPriceSummary({ row }: { row?: ScannerRow }) {
  const price = row?.price;
  return (
    <dl
      aria-label={text.priceSummary.label}
      className="m-0 flex flex-wrap items-baseline gap-x-2.5 gap-y-1"
      data-testid="token-price-summary"
      data-status={row ? 'KNOWN' : 'UNKNOWN'}
    >
      <dt className="sr-only">{text.priceSummary.price}</dt>
      <dd className="m-0">
        {price && price.status === 'KNOWN' ? (
          <span
            className="text-[30px] leading-tight font-bold tracking-title tabular-nums"
            data-testid="token-price-summary-price"
            data-status="KNOWN"
          >
            {formatUsdPrice(price.value)}
          </span>
        ) : (
          <span
            className="text-[30px] leading-tight font-bold text-muted-foreground"
            data-testid="token-price-summary-price"
            data-status="UNKNOWN"
          >
            {text.unknown}
          </span>
        )}
      </dd>
      <dt className="sr-only">{text.priceSummary.change}</dt>
      <dd className="m-0 text-support">
        {row ? (
          <Change24hCell change={row.change24h} testId="token-price-summary-change" />
        ) : (
          <span
            className="text-muted-foreground"
            data-testid="token-price-summary-change"
            data-status="UNKNOWN"
          >
            {text.unknown}
          </span>
        )}
      </dd>
    </dl>
  );
}
