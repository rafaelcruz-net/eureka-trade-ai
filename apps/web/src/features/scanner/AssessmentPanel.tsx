'use client';

import { useEffect, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { Assessment, AssessmentFactor, ScannerRow } from '@/lib/api/guest-api';
import { DataSourceNotice } from '@/features/scanner/DataSourceNotice';
import { TokenDetailPriceChart } from '@/features/scanner/TokenDetailPriceChart';
import { TokenPriceSummary } from '@/features/scanner/TokenPriceSummary';
import { formatClock, formatDecimal, formatInstant } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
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

type Load =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'notFound' }
  | { kind: 'ready'; assessment: Assessment };

/**
 * Side panel of the assessment (US3.1, US3.2, BR3.9, BR5.2, BR5.4). A non-modal dialog next to the list: while it
 * loads only "Carregando avaliação" shows, never a provisional number; then the indicator with its level in words,
 * "maior significa mais risco", "Indicador em validação", weight version, coverage and computation time, the reason of
 * a raised level, and every factor with weight, input, source, time, stale mark and contribution; an unavailable
 * indicator shows its reason and "Avaliação: NO_TRADE". Esc or "Fechar" closes it (the screen gives the focus back to
 * the row).
 */
export function AssessmentPanel({
  chain,
  mint,
  symbol,
  timeZone,
  row,
  onClose,
  onUnauthenticated,
}: {
  chain: string;
  mint: string;
  symbol: string;
  timeZone?: string;
  /**
   * 261211-canvas-charts U3 (BR5.2), additive and optional: the line of the token in the list loaded, for the top of
   * the detail; absent when the token is no longer in it.
   */
  row?: ScannerRow;
  onClose: () => void;
  onUnauthenticated: () => void;
}) {
  const api = useApi();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });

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

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [onClose]);

  return (
    // 261206-frontend-redesign U1 (W3; BR1.15, BR1.18): the same non-modal panel (role, testids, Esc, "Fechar") in a Card
    // of the theme, beside the list from 1280 px and below it on narrower screens.
    <aside
      role="dialog"
      aria-modal="false"
      aria-labelledby="assessment-title"
      className={cn(
        cardClasses,
        'assessment-panel w-full gap-3 text-sm xl:sticky xl:top-20 xl:w-[26rem] xl:shrink-0',
      )}
      data-testid="assessment-panel"
    >
      <header className="assessment-header flex items-center justify-between gap-2">
        <h2 id="assessment-title" className="m-0 text-lg leading-7 font-bold">
          {text.title(symbol)}
        </h2>
        <Button
          type="button"
          variant="outline"
          size="sm"
          data-testid="assessment-close"
          onClick={onClose}
        >
          {text.close}
        </Button>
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
    </aside>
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
