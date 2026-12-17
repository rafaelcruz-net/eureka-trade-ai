'use client';

import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { ApiError, RequestCancelled } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type {
  PaperModeBlock,
  PnlAmount,
  PnlPeriodComparison,
  PnlSnapshotTotal,
} from '@/lib/api/guest-api';
import { AppShell } from '@/components/shell/AppShell';
import { TableScroll } from '@/components/TableScroll';
import { signColorClasses } from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { CanvasButton } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { SegmentedRadioGroup } from '@/components/ui/canvas/segmented-radio-group';
import { StatCard, statGridClasses } from '@/components/ui/canvas/stat-card';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { cn } from '@/lib/utils';
import { useSession } from '@/features/auth/SessionProvider';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { failureCode } from '@/features/pnl/by-mode';
import { formatUsd, usdSign } from '@/features/pnl/money-format';
import { modeMessages } from '@/features/pnl/mode-messages';
import { PaperLedger } from '@/features/pnl/PaperLedger';
import { PnlBotNameCell } from '@/features/pnl/PnlDeletedRow';
import {
  comparable,
  currentWindow,
  periodAddress,
  periodFromAddress,
  PNL_PERIODS,
  previousWindow,
  type PnlPeriod,
} from '@/features/pnl/pnl-period';

const text = modeMessages;
const screen = modeMessages.screen;

type Load<T> = { kind: 'loading' } | { kind: 'error'; code: string } | { kind: 'ready'; value: T };

/** The browser's time zone; the screen computes the windows in it and sends them in UTC (project.md). */
function browserTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone;
}

/** The address of /pnl with the period and the box (BR3.4): `?periodo=hoje|7d|30d&comparar=1`. */
function addressOf(period: PnlPeriod, compare: boolean): string {
  const params = new URLSearchParams();
  const value = periodAddress(period);
  if (value) {
    params.set('periodo', value);
  }
  if (compare && comparable(period)) {
    params.set('comparar', '1');
  }
  const query = params.toString();
  return query ? `/pnl?${query}` : '/pnl';
}

/** A US$ value of a card: the sign in the text and the color of the theme, never the color alone. */
function money(value: string): { text: string; className: string } {
  return { text: formatUsd(value), className: signColorClasses(usdSign(value)) };
}

function amountText(amount: PnlAmount): { text: string; className?: string } {
  return amount.status === 'KNOWN' ? money(amount.value) : { text: text.screen.unknown };
}

function snapshotText(total: PnlSnapshotTotal): string {
  return total.kind === 'KNOWN' ? formatUsd(total.amount) : screen.unknown;
}

/**
 * S6 - P&L PAPER. 261216-web-canvas-fidelity U3 (F1, F2, F8; BR3.4, BR3.5, BR3.14, BR3.15, BR3.20, BR3.23; Q5 to Q8;
 * board WebPnl): the screen is rebuilt from its board and is PAPER only (h1 "P&L PAPER"). The periods Hoje, 7 dias, 30
 * dias and Tudo are native radios under the segmented look (D3-5); the box "Comparar com o período anterior" is
 * disabled with its explanation in 30 dias and Tudo; the address keeps the period and the box (`periodo`, `comparar`),
 * and an old `periodo=intervalo` opens on Tudo. The four numbers (Realizado, Não realizado, Total do período and Ordens
 * PAPER) come from the PAPER block of `GET /api/v1/pnl/by-mode`; only the total shows the previous period, up to the last
 * whole hour (D3-4), read from `GET /api/v1/pnl` with the two windows only when the box is checked. "P&L por bot" lists
 * the PAPER lines (the deleted bots included) and "Ledger e conciliação" closes the screen. Each read has its own
 * loading and error; a change of the period or of the box aborts the reads in progress before the new ones. Gone: the
 * Intervalo, the REAL block, "Ver por token" and the comparison of a PAPER bot with a REAL one (Q7). Nothing is ever
 * added across the modes: nothing REAL is read here.
 */
export function PnlScreen({ timeZone, now }: { timeZone?: string; now?: Date } = {}) {
  const zone = timeZone ?? browserTimeZone();
  const status = useRequireSession('/pnl');
  const api = useApi();
  const router = useRouter();
  const search = useSearchParams();
  const { expire } = useSession();
  const clock = useCallback(() => now ?? new Date(), [now]);
  const [period, setPeriod] = useState<PnlPeriod>(() => periodFromAddress(search?.get('periodo')));
  const [compare, setCompare] = useState<boolean>(() => search?.get('comparar') === '1');
  const [block, setBlock] = useState<Load<PaperModeBlock>>({ kind: 'loading' });
  const [comparison, setComparison] = useState<Load<PnlPeriodComparison> | null>(null);
  const [names, setNames] = useState<ReadonlyMap<string, string>>(new Map());
  const [attempt, setAttempt] = useState(0);
  const comparing = compare && comparable(period);

  /** A failure that is not the business of a card: cancelled (ignored) or the expired session. */
  const handled = useCallback(
    (failure: unknown) => {
      if (
        failure instanceof RequestCancelled ||
        (failure instanceof DOMException && failure.name === 'AbortError')
      ) {
        return true;
      }
      if (failure instanceof ApiError && failure.status === 401) {
        expire();
        return true;
      }
      return false;
    },
    [expire],
  );

  useEffect(() => {
    if (status !== 'authenticated') {
      return;
    }
    const controller = new AbortController();
    const at = clock();
    const current = currentWindow(period, zone, at);
    setBlock({ kind: 'loading' });
    api
      .getPnlByMode(
        {
          market: 'PAPER',
          period: current ? { kind: 'RANGE', from: current.from, to: current.to } : { kind: 'ALL' },
        },
        { signal: controller.signal },
      )
      .then((answer) => {
        if (controller.signal.aborted) {
          return;
        }
        const paper = answer.paper;
        setBlock(
          paper === undefined || paper.status === 'UNAVAILABLE'
            ? { kind: 'error', code: paper?.correlationId ?? 'UNAVAILABLE' }
            : { kind: 'ready', value: paper },
        );
      })
      .catch((failure: unknown) => {
        if (!handled(failure) && !controller.signal.aborted) {
          setBlock({ kind: 'error', code: failureCode(failure) });
        }
      });
    const previous = comparing ? previousWindow(period, zone, at) : null;
    if (current && previous) {
      setComparison({ kind: 'loading' });
      api
        .getPnl(
          { from: current.from, to: current.to, previous },
          { signal: controller.signal, retry: false },
        )
        .then((report) => {
          if (!controller.signal.aborted) {
            setComparison(
              report.comparison
                ? { kind: 'ready', value: report.comparison }
                : { kind: 'error', code: 'NO_COMPARISON' },
            );
          }
        })
        .catch((failure: unknown) => {
          if (!handled(failure) && !controller.signal.aborted) {
            setComparison({ kind: 'error', code: failureCode(failure) });
          }
        });
    } else {
      setComparison(null);
    }
    return () => controller.abort();
  }, [api, attempt, clock, comparing, handled, period, status, zone]);

  // The names of the bots of the ledger, read once (one read, never one per entry).
  useEffect(() => {
    if (status !== 'authenticated') {
      return;
    }
    const controller = new AbortController();
    api.listBots({ market: 'PAPER', limit: 100 }, { signal: controller.signal }).then(
      (page) =>
        setNames((known) =>
          withNames(
            known,
            page.items.map((bot) => [bot.botId, bot.name]),
          ),
        ),
      () => undefined,
    );
    return () => controller.abort();
  }, [api, status]);

  const botNames = useMemo(() => {
    if (block.kind !== 'ready') {
      return names;
    }
    return withNames(
      names,
      block.value.bots.map((bot) => [bot.botId, bot.name]),
    );
  }, [block, names]);

  function choosePeriod(next: PnlPeriod) {
    // BR3.4: in 30 dias and Tudo the box is disabled AND unchecked; it never comes back checked by itself.
    const keep = compare && comparable(next);
    setPeriod(next);
    setCompare(keep);
    router.replace(addressOf(next, keep));
  }

  function toggleCompare(next: boolean) {
    setCompare(next);
    router.replace(addressOf(period, next));
  }

  return (
    // 261213-canvas-fidelity U1 (BR2.1, BR2.11): the h1 (pnl-title) is drawn by the frame, with tabIndex=-1.
    <AppShell
      current="pnl"
      titleId="pnl-title"
      titleTestId="pnl-title"
      title={text.title}
      badge="paper"
      titleFocusable
      className="flex flex-col gap-6"
    >
      <div className="flex flex-wrap items-center gap-3" data-testid="pnl-toolbar">
        <SegmentedRadioGroup
          legend={screen.periodLegend}
          name="pnl-period"
          testId="pnl-periods"
          value={period}
          onChange={choosePeriod}
          options={PNL_PERIODS.map((value) => ({
            value,
            label: screen.periods[value] ?? value,
            testId: `pnl-period-${value}`,
          }))}
        />
        <label className="inline-flex items-center gap-2.5 text-sm text-text-secondary has-[input:disabled]:opacity-60">
          <input
            type="checkbox"
            className="size-[18px] accent-primary"
            data-testid="pnl-compare"
            checked={comparing}
            disabled={!comparable(period)}
            aria-describedby={comparable(period) ? undefined : 'pnl-compare-note'}
            onChange={(event) => toggleCompare(event.target.checked)}
          />
          {screen.compare}
        </label>
        {!comparable(period) && (
          <span
            id="pnl-compare-note"
            className="text-support text-muted-foreground"
            data-testid="pnl-compare-note"
          >
            {screen.compareOnlyShort}
          </span>
        )}
      </div>
      <div className="flex flex-col gap-6" data-testid="pnl-block-PAPER">
        <PaperBlock
          block={block}
          comparison={comparison}
          timeZone={zone}
          onRetry={() => setAttempt((value) => value + 1)}
        />
      </div>
      <PaperLedger timeZone={zone} now={clock} botNames={botNames} />
    </AppShell>
  );
}

function withNames(
  known: ReadonlyMap<string, string>,
  pairs: Array<[string, string]>,
): ReadonlyMap<string, string> {
  const next = new Map(known);
  for (const [id, name] of pairs) {
    next.set(id, name);
  }
  return next;
}

/** The four numbers and "P&L por bot" of the PAPER block, each state in the card of the board (BR3.20). */
function PaperBlock({
  block,
  comparison,
  timeZone,
  onRetry,
}: {
  block: Load<PaperModeBlock>;
  comparison: Load<PnlPeriodComparison> | null;
  timeZone: string;
  onRetry: () => void;
}) {
  if (block.kind === 'loading') {
    return (
      <CanvasCard>
        <p role="status" aria-busy="true" className="my-0" data-testid="pnl-block-PAPER-loading">
          {screen.loading}
        </p>
      </CanvasCard>
    );
  }
  if (block.kind === 'error') {
    return (
      <CanvasNotice role="alert" variant="warning" data-testid="pnl-block-PAPER-error">
        <p>{screen.error}</p>
        <p className="text-support" data-testid="pnl-block-PAPER-code">
          {text.supportCode(block.code)}
        </p>
        <CanvasButton
          type="button"
          variant="secondary"
          size="sm"
          className="mt-2"
          data-testid="pnl-block-PAPER-retry"
          onClick={onRetry}
        >
          {text.retry}
        </CanvasButton>
      </CanvasNotice>
    );
  }
  const paper = block.value;
  const realized = money(paper.realized);
  const unrealized = amountText(paper.unrealized);
  const total = amountText(paper.total);
  const orders = paper.paperOrders;
  return (
    <>
      <div className={statGridClasses} data-testid="pnl-block-PAPER-cards">
        <StatCard
          label={text.realized}
          value={realized.text}
          valueClassName={realized.className}
          valueTestId="pnl-block-PAPER-realized"
        />
        <StatCard
          label={text.unrealized}
          value={unrealized.text}
          valueClassName={unrealized.className}
          valueTestId="pnl-block-PAPER-unrealized"
        />
        <StatCard
          label={text.periodTotal}
          value={total.text}
          valueClassName={total.className}
          valueTestId="pnl-block-PAPER-total"
          extra={comparison ? <PreviousLine comparison={comparison} /> : undefined}
          extraTestId="pnl-previous"
        />
        <StatCard
          label={screen.paperOrders}
          value={orders?.kind === 'KNOWN' ? String(orders.count) : screen.unknown}
          valueTestId="pnl-block-PAPER-orders"
        />
      </div>
      <p
        role="note"
        className="my-0 text-support text-muted-foreground"
        data-testid="pnl-block-PAPER-disclaimer"
      >
        {paper.disclaimer}
      </p>
      {paper.empty ? (
        <CanvasCard data-testid="pnl-block-PAPER-empty">
          <p className="my-0">{screen.empty}</p>
          <div>
            <CanvasButton asChild variant="primary">
              <Link href="/bots/new">{screen.emptyLink}</Link>
            </CanvasButton>
          </div>
        </CanvasCard>
      ) : (
        <CanvasCard
          as="section"
          aria-labelledby="pnl-by-bot-title"
          data-testid="pnl-block-PAPER-by-bot"
        >
          <div className="flex flex-wrap items-center gap-3">
            <h2 id="pnl-by-bot-title" className={canvasCardTitleClasses}>
              {text.byBot}
            </h2>
            <span className="ml-auto text-support text-muted-foreground">{text.byBotNote}</span>
          </div>
          {paper.bots.length === 0 ? (
            <p className="my-0 text-sm text-muted-foreground">{screen.noBots}</p>
          ) : (
            <TableScroll label={text.byBot} testId="pnl-block-PAPER-bots-scroll">
              <Table data-testid="pnl-block-PAPER-bots" className="min-w-[640px]">
                <TableHeader>
                  <TableRow>
                    <TableHead scope="col">{text.columns.bot}</TableHead>
                    <TableHead scope="col" className="text-right">
                      {text.columns.realized}
                    </TableHead>
                    <TableHead scope="col" className="text-right">
                      {text.columns.unrealized}
                    </TableHead>
                    <TableHead scope="col" className="text-right">
                      {text.columns.total}
                    </TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {paper.bots.map((bot) => (
                    <TableRow key={bot.botId} data-testid={`pnl-block-PAPER-bot-${bot.botId}`}>
                      <PnlBotNameCell
                        name={bot.name}
                        deletedAt={bot.deletedAt}
                        timeZone={timeZone}
                        testId={`pnl-block-PAPER-bot-name-${bot.botId}`}
                      />
                      <MoneyCell
                        value={money(bot.realized)}
                        testId={`pnl-block-PAPER-bot-realized-${bot.botId}`}
                      />
                      <MoneyCell
                        value={amountText(bot.unrealized)}
                        testId={`pnl-block-PAPER-bot-unrealized-${bot.botId}`}
                      />
                      <MoneyCell
                        value={amountText(bot.total)}
                        testId={`pnl-block-PAPER-bot-total-${bot.botId}`}
                        strong
                      />
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableScroll>
          )}
        </CanvasCard>
      )}
    </>
  );
}

function MoneyCell({
  value,
  testId,
  strong = false,
}: {
  value: { text: string; className?: string };
  testId: string;
  strong?: boolean;
}) {
  const unknown = value.text === screen.unknown;
  return (
    <TableCell className="text-right">
      {unknown ? (
        <Badge variant="neutral" data-testid={testId} data-status="UNKNOWN">
          {value.text}
        </Badge>
      ) : (
        <span
          className={cn(
            'font-mono text-support tabular-nums',
            strong && 'font-medium',
            value.className,
          )}
          data-testid={testId}
        >
          {value.text}
        </span>
      )}
    </TableCell>
  );
}

/** BR3.23: the line of the previous period, only on the card of the total; unknown is "desconhecido", never zero. */
function PreviousLine({ comparison }: { comparison: Load<PnlPeriodComparison> }) {
  if (comparison.kind === 'loading') {
    return <span aria-live="polite">{screen.previousLoading}</span>;
  }
  if (comparison.kind === 'error') {
    return <span>{screen.previousFailed}</span>;
  }
  return <span aria-live="polite">{screen.previous(snapshotText(comparison.value.previous))}</span>;
}
