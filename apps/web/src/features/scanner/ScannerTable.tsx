'use client';

import type { MarketValue, ScannerRow, TokenTrend } from '@/lib/api/guest-api';
import { formatClock } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import { TableScroll } from '@/components/TableScroll';
import { Badge } from '@/components/ui/badge';
import { TokenAvatar } from '@/components/ui/canvas/token-avatar';
import { MarketValueCell } from '@/features/scanner/MarketValueCell';
import { Change24hCell } from '@/features/scanner/Change24hCell';
import { formatUsdCompact, formatUsdPrice } from '@/features/scanner/market-format';
import { TrendCell, type TrendCellState } from '@/features/scanner/TrendCell';

const text = messages.scanner;

export function rowKey(row: Pick<ScannerRow, 'chain' | 'mint'>): string {
  return `${row.chain}:${row.mint}`;
}

/** The part of the read of the trend the table shows. */
export type TableTrend = {
  state: TrendCellState | 'idle';
  trends: ReadonlyMap<string, TokenTrend>;
  asOf?: string;
};

const NO_TREND: TableTrend = { state: 'idle', trends: new Map() };

const head = 'px-4 py-3 text-left text-xs font-semibold text-muted-foreground';
const headRight = `${head} text-right`;
const cell = 'px-4 py-3.5 align-middle';
const money = `${cell} text-right font-mono text-support`;

/** The source and the time of the first known value of the row (price, then volume, then liquidity). */
function sourceLine(row: ScannerRow, timeZone?: string): string {
  const known = [row.price, row.volume24h, row.liquidity].find(
    (value): value is Extract<MarketValue, { status: 'KNOWN' }> => value.status === 'KNOWN',
  );
  return known
    ? text.tokenSource(known.source.name, formatClock(new Date(known.observedAt), timeZone))
    : text.unknown;
}

/**
 * The list of S3 (US2.2). Rows are keyed by chain + mint, so data refreshes keep the selected row and the focus where
 * they were. The symbol button of a row opens the detail of the token with a click or Enter (BR5.3) without reloading
 * the list. The table scrolls inside its own region at 360 px; "24h" and "Tendência" take no focus.
 *
 * 261216-web-canvas-fidelity U2 (BR2.10, BR2.12; board Scanner): the card "Tokens" of the board - the h2 inside the
 * card, the table of 14 px (at least 780 px wide) without a visible caption, the header of 12 px 600, rows with a line
 * on top and cells of 14 px 16 px, the chosen row on the selected background of the theme. Token: the avatar (36 px),
 * the symbol in 600 over the source and the time (12 px); Preço, Volume 24h and Liquidez in mono 13 with "US$" and the
 * abbreviation; 24h in mono 13 500 ("▲ 12,4%"); Tendência, the line of 96 by 28 (flat when unknown); Cobertura, the
 * badge "Completa" or "Parcial". The address of the token stays in the detail. The test ids of today stay.
 */
export function ScannerTable({
  rows,
  selected,
  onSelect,
  timeZone,
  trend = NO_TREND,
}: {
  rows: ScannerRow[];
  selected: string | null;
  onSelect: (key: string) => void;
  timeZone?: string;
  /** 261211-canvas-charts U2: the read of the trend of the page (the cells stay in loading without it). */
  trend?: TableTrend;
}) {
  return (
    <TableScroll
      label={text.tableLabel}
      testId="scanner-table-scroll"
      className="rounded-none border-0"
    >
      <table
        className="scanner w-full min-w-[780px] border-collapse text-sm"
        data-testid="scanner-table"
      >
        <caption className="sr-only">{text.regionLabel}</caption>
        <thead>
          <tr>
            <th scope="col" className={head} title={text.termHelp.mint}>
              {text.columns.token}
            </th>
            <th scope="col" className={headRight} title={text.columnHelp.price}>
              {text.columns.price}
            </th>
            <th scope="col" className={headRight} title={text.change24hHelp}>
              {text.change24hColumn}
            </th>
            <th scope="col" className={head} title={text.trendHelp}>
              {text.trendColumn}
            </th>
            <th scope="col" className={headRight} title={text.termHelp.volume}>
              {text.columns.volume24h}
            </th>
            <th scope="col" className={headRight} title={text.termHelp.liquidity}>
              {text.columns.liquidity}
            </th>
            <th scope="col" className={head} title={text.columnHelp.coverage}>
              {text.columns.coverage}
            </th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => {
            const key = rowKey(row);
            const id = row.mint;
            const complete = row.coverage.informed >= row.coverage.total;
            return (
              <tr
                key={key}
                aria-selected={selected === key}
                className="cursor-pointer border-t border-divider aria-selected:bg-row-selected"
                data-testid={`scanner-row-${id}`}
                onClick={() => onSelect(key)}
              >
                <th scope="row" className={`${cell} text-left font-normal whitespace-nowrap`}>
                  <span className="flex items-center gap-3">
                    <TokenAvatar symbol={row.symbol} size="md" />
                    <span className="flex flex-col items-start">
                      <button
                        type="button"
                        className="cursor-pointer rounded-sm border-0 bg-transparent p-0 text-left text-sm font-semibold text-foreground outline-none focus-visible:ring-2 focus-visible:ring-ring"
                        data-testid={`scanner-row-select-${id}`}
                        aria-pressed={selected === key}
                        aria-label={text.openAssessment(row.symbol)}
                        onClick={(event) => {
                          event.stopPropagation();
                          onSelect(key);
                        }}
                      >
                        {row.symbol}
                      </button>
                      <span
                        className="text-xs text-muted-foreground"
                        data-testid={`scanner-row-source-${id}`}
                      >
                        {sourceLine(row, timeZone)}
                      </span>
                    </span>
                  </span>
                </th>
                <td className={money}>
                  <MarketValueCell
                    value={row.price}
                    testId={`scanner-price-${id}`}
                    timeZone={timeZone}
                    format={formatUsdPrice}
                  />
                </td>
                <td className={money}>
                  <Change24hCell change={row.change24h} testId={`scanner-change24h-${id}`} />
                </td>
                <td className={cell}>
                  <TrendCell
                    state={trend.state === 'idle' ? 'loading' : trend.state}
                    trend={trend.trends.get(key)}
                    asOf={trend.asOf}
                    testId={`scanner-trend-${id}`}
                  />
                </td>
                <td className={money}>
                  <MarketValueCell
                    value={row.volume24h}
                    testId={`scanner-volume-${id}`}
                    timeZone={timeZone}
                    format={formatUsdCompact}
                  />
                </td>
                <td className={money}>
                  <MarketValueCell
                    value={row.liquidity}
                    testId={`scanner-liquidity-${id}`}
                    timeZone={timeZone}
                    format={formatUsdCompact}
                  />
                </td>
                <td className={cell} data-testid={`scanner-coverage-${id}`}>
                  <Badge
                    variant={complete ? 'success' : 'warning'}
                    title={text.coverageLabel(row.coverage.informed, row.coverage.total)}
                  >
                    {complete ? text.coverageFull : text.coveragePartial}
                    <span className="sr-only">
                      {' '}
                      ({text.coverageLabel(row.coverage.informed, row.coverage.total)})
                    </span>
                  </Badge>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </TableScroll>
  );
}
