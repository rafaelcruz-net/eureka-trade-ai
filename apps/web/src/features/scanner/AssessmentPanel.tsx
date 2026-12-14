'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { Assessment, AssessmentFactor, ScannerRow } from '@/lib/api/guest-api';
import { DataSourceNotice } from '@/features/scanner/DataSourceNotice';
import { MarketValueCell } from '@/features/scanner/MarketValueCell';
import { RiskCell } from '@/features/scanner/RiskCell';
import { TokenDetailPriceChart } from '@/features/scanner/TokenDetailPriceChart';
import { TokenPriceSummary } from '@/features/scanner/TokenPriceSummary';
import { formatClock, formatDecimal, formatInstant } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import { Badge } from '@/components/ui/badge';
import { buttonVariants } from '@/components/ui/button';
import { cardClasses } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import {
  Table,
  TableBody,
  TableCaption,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';

const text = messages.assessment;
const scanner = messages.scanner;
const detail = messages.scanner.tokenDetail;

type Load =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'notFound' }
  | { kind: 'ready'; assessment: Assessment };

/** The token chosen in the list. */
export interface SelectedToken {
  chain: string;
  mint: string;
  symbol: string;
}

/**
 * The address of the assistant with the token (C6; BR4.4): `/bots/new?chain=<chain>&mint=<mint>`, each value encoded.
 */
export function createBotHref(token: Pick<SelectedToken, 'chain' | 'mint'>): string {
  return `/bots/new?${new URLSearchParams({ chain: token.chain, mint: token.mint }).toString()}`;
}

/**
 * BR4.7: Esc clears the choice unless the event was already handled, the focus is in a text field or a select (the
 * native Esc of a `type="search"` field clears its text, not the choice), or inside a dialog (the Feedback dialog and
 * the menu sheet close by themselves).
 */
function escClearsTheChoice(event: KeyboardEvent): boolean {
  if (event.key !== 'Escape' || event.defaultPrevented) {
    return false;
  }
  const target = event.target instanceof Element ? event.target : null;
  if (target?.closest('input, select, textarea')) {
    return false;
  }
  return !target?.closest('[role="dialog"]');
}

/**
 * The token detail of the scanner (US2.3, US3.1, US3.2; BR3.9, BR5.2, BR5.4).
 *
 * 261213-canvas-fidelity U2 (BR4.1 to BR4.4, BR4.7; desvios nº 6 e nº 9): an `aside` always present right after the
 * table (the role `complementary`, never a dialog, no "Fechar"). Without a chosen token it shows only "Escolha um token
 * na lista." and calls nothing, named "Detalhe do token" by the catalog; with one, it is named by the h2 with the
 * symbol and shows, in this order, the line "fonte · horário", the price and the 24 h change, the chart with 1h, 4h and
 * 1D, the fields Liquidez, Volume 24h, Holders, Idade and Risco (each with its own `data-status`), the block of the
 * Indicator of today unchanged, and the link "Criar bot PAPER com este token". Esc clears the choice (the screen gives
 * the focus back to the row).
 */
export function AssessmentPanel({
  token,
  timeZone,
  row,
  onClose,
  onUnauthenticated,
}: {
  token: SelectedToken | null;
  timeZone?: string;
  /**
   * 261211-canvas-charts U3 (BR5.2), additive and optional: the line of the token in the list loaded, for the top of
   * the detail and its fields; absent when the token is no longer in it.
   */
  row?: ScannerRow;
  /** Clears the choice (Esc). */
  onClose: () => void;
  onUnauthenticated: () => void;
}) {
  useEffect(() => {
    if (!token) {
      return undefined;
    }
    const onKey = (event: KeyboardEvent) => {
      if (escClearsTheChoice(event)) {
        onClose();
      }
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [token, onClose]);

  return (
    <aside
      aria-labelledby={token ? 'assessment-title' : undefined}
      aria-label={token ? undefined : detail.label}
      className={cn(
        cardClasses,
        'assessment-panel w-full gap-3 text-sm xl:sticky xl:top-20 xl:w-80 xl:shrink-0',
      )}
      data-testid="assessment-panel"
    >
      {token ? (
        <TokenDetail
          key={`${token.chain}:${token.mint}`}
          token={token}
          row={row}
          timeZone={timeZone}
          onUnauthenticated={onUnauthenticated}
        />
      ) : (
        <p className="m-0 text-muted-foreground" data-testid="assessment-empty">
          {detail.empty}
        </p>
      )}
    </aside>
  );
}

function TokenDetail({
  token,
  row,
  timeZone,
  onUnauthenticated,
}: {
  token: SelectedToken;
  row?: ScannerRow;
  timeZone?: string;
  onUnauthenticated: () => void;
}) {
  const api = useApi();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const { chain, mint, symbol } = token;

  useEffect(() => {
    let current = true;
    setLoad({ kind: 'loading' });
    api
      .getAssessment(chain, mint)
      .then((assessment) => {
        if (current) {
          setLoad({ kind: 'ready', assessment });
        }
      })
      .catch((failure: unknown) => {
        if (!current) {
          return;
        }
        if (failure instanceof ApiError && failure.status === 401) {
          onUnauthenticated();
          return;
        }
        setLoad(
          failure instanceof ApiError && failure.status === 404
            ? { kind: 'notFound' }
            : { kind: 'error' },
        );
      });
    return () => {
      current = false;
    };
  }, [api, chain, mint, onUnauthenticated]);

  const price = row?.price;
  return (
    <>
      <header className="assessment-header grid gap-0.5">
        <h2 id="assessment-title" className="m-0 text-lg leading-7 font-bold">
          {symbol}
        </h2>
        <p className="m-0 text-xs text-muted-foreground" data-testid="assessment-source-time">
          {price && price.status === 'KNOWN'
            ? detail.sourceTime(
                price.source.name,
                formatClock(new Date(price.observedAt), timeZone),
              )
            : scanner.unknown}
        </p>
      </header>
      {/* 261211-canvas-charts U3 (BR5.1, BR5.2): the top and the price chart, before the assessment and outside its
          live region, so the quiet re-read of 5 minutes is never announced; the assessment never waits for them. */}
      <TokenPriceSummary row={row} />
      <TokenDetailPriceChart
        key={`${chain}:${mint}`}
        chain={chain}
        mint={mint}
        symbol={symbol}
        timeZone={timeZone}
        onUnauthenticated={onUnauthenticated}
      />
      <TokenFields row={row} timeZone={timeZone} />
      <div aria-live="polite" aria-busy={load.kind === 'loading'} className="grid gap-3">
        {load.kind === 'loading' && (
          <div className="grid gap-2">
            <p role="status" className="m-0" data-testid="assessment-loading">
              {text.loading}
            </p>
            <Skeleton className="h-6 w-1/2" />
            <Skeleton className="h-24 w-full" />
          </div>
        )}
        {load.kind === 'error' && (
          <p
            role="alert"
            className="m-0 rounded-lg border border-l-4 border-border border-l-destructive bg-popover px-4 py-3"
            data-testid="assessment-error"
          >
            {text.error}
          </p>
        )}
        {load.kind === 'notFound' && (
          <p className="m-0" data-testid="assessment-not-found">
            {text.notFound}
          </p>
        )}
        {load.kind === 'ready' && <Detail assessment={load.assessment} timeZone={timeZone} />}
      </div>
      {/* BR4.4 (C6): for any token shown, with or without unknown fields; it never classifies the token. */}
      <Link
        href={createBotHref(token)}
        className={cn(buttonVariants({ size: 'lg' }), 'w-full')}
        data-testid="assessment-create-bot"
      >
        {detail.createBot}
      </Link>
    </>
  );
}

/** The neutral badge of a field the list no longer has: never an old value as the current one, never zero. */
function UnknownField({ testId }: { testId: string }) {
  return (
    <span className="inline-flex" data-testid={testId} data-status="UNKNOWN">
      <Badge variant="neutral">
        <span aria-hidden="true">?</span> {scanner.unknown}
      </Badge>
    </span>
  );
}

/** BR4.2: Liquidez, Volume 24h, Holders, Idade and Risco of the line, each with its own test id and status. */
function TokenFields({ row, timeZone }: { row?: ScannerRow; timeZone?: string }) {
  const value = (
    testId: string,
    field: 'liquidity' | 'volume24h' | 'holders' | 'ageMinutes',
    unit?: (formatted: string) => string,
  ) =>
    row ? (
      <MarketValueCell value={row[field]} testId={testId} unit={unit} timeZone={timeZone} />
    ) : (
      <UnknownField testId={testId} />
    );
  const items = [
    { label: detail.liquidity, node: value('assessment-liquidity', 'liquidity') },
    { label: detail.volume24h, node: value('assessment-volume', 'volume24h') },
    { label: detail.holders, node: value('assessment-holders', 'holders') },
    { label: detail.age, node: value('assessment-age', 'ageMinutes', scanner.minutes) },
    {
      label: detail.risk,
      node: row ? (
        <RiskCell risk={row.risk} testId="assessment-risk" />
      ) : (
        <UnknownField testId="assessment-risk" />
      ),
    },
  ];
  return (
    <dl className="m-0 grid grid-cols-2 gap-x-4 gap-y-2" data-testid="assessment-fields">
      {items.map((item) => (
        <div key={item.label} className="grid gap-0.5">
          <dt className="text-xs text-muted-foreground">{item.label}</dt>
          <dd className="m-0">{item.node}</dd>
        </div>
      ))}
    </dl>
  );
}

function Detail({ assessment, timeZone }: { assessment: Assessment; timeZone?: string }) {
  const risk = assessment.risk;
  return (
    <div className="grid gap-2 [&_p]:m-0" data-testid="assessment-detail">
      <p
        className="badge-validation w-fit rounded-md border border-warning px-2 py-0.5 text-xs font-semibold text-warning"
        data-testid="assessment-in-validation"
      >
        {text.inValidation}
      </p>
      {risk.status === 'AVAILABLE' ? (
        <>
          <p className="assessment-score text-xl font-semibold" data-testid="assessment-score">
            {text.score(risk.score)} — {scanner.riskBand[risk.band] ?? risk.band}
          </p>
          <p data-testid="assessment-scale">{text.scale}</p>
          {assessment.bandRaisedByUnknown && (
            <p
              className="rounded-lg border border-l-4 border-border border-l-warning bg-popover px-4 py-2"
              data-testid="assessment-raised"
            >
              ⚠ {text.raisedByUnknown}
            </p>
          )}
        </>
      ) : (
        <div className="grid gap-1" data-testid="assessment-unavailable">
          <p className="assessment-score text-xl font-semibold">{text.unavailable}</p>
          <p data-testid="assessment-unavailable-reason">
            {scanner.riskReason[risk.reason] ?? risk.reason}
          </p>
        </div>
      )}
      <p data-testid="assessment-decision">{text.decision(assessment.decisionHint)}</p>
      <p data-testid="assessment-version">{text.version(assessment.weightSetVersion)}</p>
      <p data-testid="assessment-coverage">
        {text.coverage(formatDecimal(assessment.coverage), formatDecimal(assessment.minCoverage))}
      </p>
      <p data-testid="assessment-computed-at">
        {text.computedAt(formatClock(new Date(assessment.computedAt), timeZone))}
      </p>
      <DataSourceNotice dataSource={assessment.dataSource} testIdPrefix="assessment" />
      <div className="max-w-full overflow-x-auto">
        <Table className="factors text-xs" data-testid="assessment-factors">
          <TableCaption className="caption-top mt-0 mb-2 text-left">
            {text.factorsCaption}
          </TableCaption>
          <TableHeader>
            <TableRow>
              <TableHead scope="col">{text.factorColumns.factor}</TableHead>
              <TableHead scope="col">{text.factorColumns.weight}</TableHead>
              <TableHead scope="col">{text.factorColumns.input}</TableHead>
              <TableHead scope="col">{text.factorColumns.source}</TableHead>
              <TableHead scope="col">{text.factorColumns.contribution}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {assessment.factors.map((factor) => (
              <FactorRow key={factor.factorId} factor={factor} timeZone={timeZone} />
            ))}
          </TableBody>
        </Table>
      </div>
    </div>
  );
}

function FactorRow({ factor, timeZone }: { factor: AssessmentFactor; timeZone?: string }) {
  const input = factor.input;
  const contribution = factor.contribution;
  return (
    <TableRow data-testid={`assessment-factor-${factor.factorId}`}>
      <th scope="row" className="px-3 py-2 text-left align-middle font-medium">
        {text.factorLabel[factor.factorId] ?? factor.label}
      </th>
      <TableCell>{text.weight(formatDecimal(factor.weight))}</TableCell>
      <TableCell data-status={input.status}>
        {input.status === 'KNOWN' ? (
          <>
            {formatDecimal(input.value)}
            {input.stale && (
              <span
                className="badge-stale text-warning"
                data-testid={`assessment-factor-${factor.factorId}-stale`}
              >
                {' '}
                ⚠ {scanner.stale}
              </span>
            )}
          </>
        ) : (
          // 261210-restyle-v2 U1 (BR4.3, BR4.5, BR6.3): unknown takes the `neutral` badge, with the "?" mark and the
          // text read by the tests kept; never a zero.
          <Badge variant="neutral" className="whitespace-normal">
            <span aria-hidden="true">?</span> {scanner.unknown} —{' '}
            {scanner.unknownReason[input.reason] ?? input.reason}
          </Badge>
        )}
      </TableCell>
      <TableCell>
        {input.status === 'KNOWN'
          ? `${input.source.name} · ${formatInstant(input.observedAt, timeZone)}`
          : (input.source?.name ?? text.noSource)}
      </TableCell>
      <TableCell data-testid={`assessment-factor-${factor.factorId}-contribution`}>
        {typeof contribution === 'string' ? formatDecimal(contribution) : text.contributionUnknown}
      </TableCell>
    </TableRow>
  );
}
