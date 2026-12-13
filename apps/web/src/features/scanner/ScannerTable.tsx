'use client';

import type { ScannerRow, TokenTrend } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { Address } from '@/components/Address';
import { TableScroll } from '@/components/TableScroll';
import { Button } from '@/components/ui/button';
import {
  Table,
  TableBody,
  TableCaption,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { MarketValueCell } from '@/features/scanner/MarketValueCell';
import { RiskCell } from '@/features/scanner/RiskCell';
import { Change24hCell } from '@/features/scanner/Change24hCell';
import { TrendCell, type TrendCellState } from '@/features/scanner/TrendCell';

const text = messages.scanner;

export function rowKey(row: Pick<ScannerRow, 'chain' | 'mint'>): string {
  return `${row.chain}:${row.mint}`;
}

const numeric = 'text-right';

/** The part of the read of the trend the table shows. */
export type TableTrend = {
  state: TrendCellState | 'idle';
  trends: ReadonlyMap<string, TokenTrend>;
  asOf?: string;
};

const NO_TREND: TableTrend = { state: 'idle', trends: new Map() };

/**
 * The 7 fields of S3 plus the column "Risco" (U4). Rows are keyed by chain + mint, so data refreshes keep the selected
 * row and the focus where they were. The symbol button of a row opens the assessment panel with a click or Enter
 * (BR5.3) without reloading the list.
 *
 * 261206-frontend-redesign U1 (W3; BR1.4, BR1.9, BR1.15, BR1.23): the Table of the theme over the same native markup
 * (tbody, tr, th[title], td), inside its own TableScroll region so the page never scrolls sideways at 360 px. The
 * coverage column keeps its text and test id; the cells keep their own tooltip.
 *
 * 261211-canvas-charts U2 (BR4.1, BR4.6): "24h" right after the price and "Tendência" last; neither takes the focus,
 * so the Tab order of a row does not change, and both scroll inside the same TableScroll at 360 px.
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
    <TableScroll label={text.regionLabel} testId="scanner-table-scroll">
      <Table className="scanner bg-card" data-testid="scanner-table">
        <TableCaption className="caption-top px-3 pt-2 text-left">{text.regionLabel}</TableCaption>
        <TableHeader>
          <TableRow>
            <TableHead scope="col" title={text.termHelp.mint}>
              {text.columns.token}
            </TableHead>
            <TableHead scope="col" className={numeric} title={text.columnHelp.price}>
              {text.columns.price}
            </TableHead>
            <TableHead scope="col" className={numeric} title={text.change24hHelp}>
              {text.change24hColumn}
            </TableHead>
            <TableHead scope="col" className={numeric} title={text.termHelp.liquidity}>
              {text.columns.liquidity}
            </TableHead>
            <TableHead scope="col" className={numeric} title={text.termHelp.volume}>
              {text.columns.volume24h}
            </TableHead>
            <TableHead scope="col" className={numeric} title={text.termHelp.holders}>
              {text.columns.holders}
            </TableHead>
            <TableHead scope="col" className={numeric} title={text.columnHelp.age}>
              {text.columns.age}
            </TableHead>
            <TableHead scope="col" className={numeric} title={text.columnHelp.coverage}>
              {text.columns.coverage}
            </TableHead>
            <TableHead scope="col" className={numeric}>
              {text.riskColumn}
            </TableHead>
            <TableHead scope="col" title={text.trendHelp}>
              {text.trendColumn}
            </TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {rows.map((row) => {
            const key = rowKey(row);
            const id = row.mint;
            return (
              <TableRow
                key={key}
                aria-selected={selected === key}
                className="cursor-pointer"
                data-testid={`scanner-row-${id}`}
                onClick={() => onSelect(key)}
              >
                <th
                  scope="row"
                  className="px-3 py-2 text-left align-middle font-normal whitespace-nowrap"
                >
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    className="font-semibold"
                    data-testid={`scanner-row-select-${id}`}
                    aria-pressed={selected === key}
                    aria-label={text.openAssessment(row.symbol)}
                    onClick={(event) => {
                      event.stopPropagation();
                      onSelect(key);
                    }}
                  >
                    {row.symbol}
                  </Button>{' '}
                  <Address
                    value={row.mint}
                    className="text-xs text-muted-foreground"
                    testId={`scanner-row-mint-${id}`}
                  />
                </th>
                <TableCell className={numeric}>
                  <MarketValueCell
                    value={row.price}
                    testId={`scanner-price-${id}`}
                    timeZone={timeZone}
                  />
                </TableCell>
                <TableCell className={numeric}>
                  <Change24hCell change={row.change24h} testId={`scanner-change24h-${id}`} />
                </TableCell>
                <TableCell className={numeric}>
                  <MarketValueCell
                    value={row.liquidity}
                    testId={`scanner-liquidity-${id}`}
                    timeZone={timeZone}
                  />
                </TableCell>
                <TableCell className={numeric}>
                  <MarketValueCell
                    value={row.volume24h}
                    testId={`scanner-volume-${id}`}
                    timeZone={timeZone}
                  />
                </TableCell>
                <TableCell className={numeric}>
                  <MarketValueCell
                    value={row.holders}
                    testId={`scanner-holders-${id}`}
                    timeZone={timeZone}
                  />
                </TableCell>
                <TableCell className={numeric}>
                  <MarketValueCell
                    value={row.ageMinutes}
                    testId={`scanner-age-${id}`}
                    unit={text.minutes}
                    timeZone={timeZone}
                  />
                </TableCell>
                <TableCell className={numeric} data-testid={`scanner-coverage-${id}`}>
                  {text.coverage(row.coverage.informed, row.coverage.total)}
                </TableCell>
                <TableCell className={numeric}>
                  <RiskCell risk={row.risk} testId={`scanner-risk-${id}`} />
                </TableCell>
                <TableCell>
                  <TrendCell
                    state={trend.state === 'idle' ? 'loading' : trend.state}
                    trend={trend.trends.get(key)}
                    asOf={trend.asOf}
                    testId={`scanner-trend-${id}`}
                  />
                </TableCell>
              </TableRow>
            );
          })}
        </TableBody>
      </Table>
    </TableScroll>
  );
}
