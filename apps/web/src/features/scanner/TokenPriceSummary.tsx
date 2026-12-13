import type { ScannerRow } from '@/lib/api/guest-api';
import { formatDecimal } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import { Badge } from '@/components/ui/badge';
import { Change24hCell } from '@/features/scanner/Change24hCell';

const text = messages.scanner;

function UnknownBadge({ testId }: { testId: string }) {
  return (
    <span className="inline-flex" data-testid={testId} data-status="UNKNOWN">
      <Badge variant="neutral">
        <span aria-hidden="true">?</span> {text.unknown}
      </Badge>
    </span>
  );
}

/**
 * 261211-canvas-charts U3 (BR5.2; AC3.2.3): the top of the token detail, the current price and the 24 h change of the
 * line already loaded by the scanner, with the formatting of the cells of today and without any read of its own. It
 * follows the refresh of 15 s of the list; when the token is no longer in the list loaded it shows the neutral badge of
 * the unknown, never an old value as the current one.
 */
export function TokenPriceSummary({ row }: { row?: ScannerRow }) {
  const price = row?.price;
  return (
    <dl
      aria-label={text.priceSummary.label}
      className="m-0 flex flex-wrap items-end gap-x-6 gap-y-1"
      data-testid="token-price-summary"
      data-status={row ? 'KNOWN' : 'UNKNOWN'}
    >
      <div className="grid gap-0.5">
        <dt className="text-xs text-muted-foreground">{text.priceSummary.price}</dt>
        <dd className="m-0">
          {price && price.status === 'KNOWN' ? (
            <span
              className="font-mono text-lg font-semibold tabular-nums"
              data-testid="token-price-summary-price"
              data-status="KNOWN"
            >
              {formatDecimal(price.value)}
            </span>
          ) : (
            <UnknownBadge testId="token-price-summary-price" />
          )}
        </dd>
      </div>
      <div className="grid gap-0.5">
        <dt className="text-xs text-muted-foreground">{text.priceSummary.change}</dt>
        <dd className="m-0">
          {row ? (
            <Change24hCell change={row.change24h} testId="token-price-summary-change" />
          ) : (
            <UnknownBadge testId="token-price-summary-change" />
          )}
        </dd>
      </div>
    </dl>
  );
}
