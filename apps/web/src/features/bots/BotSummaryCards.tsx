'use client';

import type { ReactNode } from 'react';
import type { LamportsAmount, PnlAmount } from '@/lib/api/guest-api';
import { cn } from '@/lib/utils';
import { signColorClasses, unknownBadgeClasses } from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { CanvasButton } from '@/components/ui/canvas/button';
import { statGridClasses } from '@/components/ui/canvas/stat-card';
import { botMessages } from '@/features/bots/messages';
import { modeMessages } from '@/features/pnl/mode-messages';
import {
  formatSol,
  formatUsd,
  formatUsdAmount,
  solSign,
  usdSign,
} from '@/features/pnl/money-format';

const text = botMessages.summaryCards;

/** The state of one read behind a card: loading, failed (never a zero) or ready. */
export type CardLoad<T> = { kind: 'loading' } | { kind: 'error' } | { kind: 'ready'; value: T };

/** The P&L of the bot since its start, in the unit of its mode; `null` when the bot has no line yet ("—"). */
export type BotPnlValue =
  | { market: 'PAPER'; amount: PnlAmount | null }
  | { market: 'REAL'; amount: LamportsAmount | null };

type PaperCards = {
  market: 'PAPER';
  /** The virtual balance set in the wizard (`virtualBalance` of the bot), never recomputed; absent in a new draft. */
  virtualBalance?: string;
  pnl: CardLoad<BotPnlValue>;
  /** The number of open lines of the report of the bot (getPnl). */
  positions: CardLoad<number>;
  /** The `total` of the page of orders, never the size of the page. */
  orders: CardLoad<number>;
  onRetryPnl: () => void;
  onRetryPositions: () => void;
  onRetryOrders: () => void;
};

type RealCards = {
  market: 'REAL';
  pnl: CardLoad<BotPnlValue>;
  onRetryPnl: () => void;
};

/**
 * 261213-canvas-fidelity U3 (BR4.4; Q7, Q18; deviation 32; WebBot): the summary cards below the section "Estado do
 * bot". A PAPER bot has four ("Saldo virtual", "P&L", "Posições abertas", "Ordens PAPER"); a REAL bot one ("P&L" in
 * SOL through features/real/money.ts). Each card shows its own read: loading, an error with "Tentar de novo: <card>"
 * that repeats only that read, or the value; an unknown P&L is "desconhecido (motivo)", never zero. No card sums the
 * modes, no text of its own, no style.
 */
export function BotSummaryCards(props: PaperCards | RealCards) {
  return (
    <section
      aria-label={text.region}
      data-testid="bot-summary-cards"
      // 261216-web-canvas-fidelity U3 (BR3.12; WebBot): the grid of the cards of a number (auto-fit of 220 px, 16 px).
      className={statGridClasses}
    >
      {props.market === 'PAPER' && (
        <SummaryCard label={text.virtualBalance} testId="bot-card-balance">
          <span className={VALUE_CLASSES}>
            {props.virtualBalance ? formatUsdAmount(props.virtualBalance) : text.noValue}
          </span>
        </SummaryCard>
      )}
      <SummaryCard
        label={text.pnl}
        testId="bot-card-pnl"
        load={props.pnl}
        onRetry={props.onRetryPnl}
      >
        {props.pnl.kind === 'ready' && <PnlValue value={props.pnl.value} />}
      </SummaryCard>
      {props.market === 'PAPER' && (
        <>
          <SummaryCard
            label={text.positions}
            testId="bot-card-positions"
            load={props.positions}
            onRetry={props.onRetryPositions}
          >
            {props.positions.kind === 'ready' && (
              <span className={VALUE_CLASSES}>{props.positions.value}</span>
            )}
          </SummaryCard>
          <SummaryCard
            label={text.orders}
            testId="bot-card-orders"
            load={props.orders}
            onRetry={props.onRetryOrders}
          >
            {props.orders.kind === 'ready' && (
              <span className={VALUE_CLASSES}>{props.orders.value}</span>
            )}
          </SummaryCard>
        </>
      )}
    </section>
  );
}

/** 261216-web-canvas-fidelity U3 (BR3.12; WebBot): the value of a card of a number, 26 px 700, tabular numbers. */
const VALUE_CLASSES = 'text-[1.625rem] font-bold tracking-title tabular-nums';

function SummaryCard({
  label,
  testId,
  load,
  onRetry,
  children,
}: {
  label: string;
  testId: string;
  load?: CardLoad<unknown>;
  onRetry?: () => void;
  children: ReactNode;
}) {
  return (
    <div
      data-testid={testId}
      data-state={load?.kind ?? 'ready'}
      // 261216-web-canvas-fidelity U3 (BR3.12; WebBot): the card of a number of the canvas (StatCard): radius 20, 20 px.
      data-slot="stat-card"
      className="flex min-w-0 flex-col gap-1.5 rounded-lg border border-border bg-card p-5 text-card-foreground [overflow-wrap:anywhere]"
    >
      <span className="text-support text-muted-foreground">{label}</span>
      {load?.kind === 'loading' && (
        <span role="status" className="text-sm" data-testid={`${testId}-loading`}>
          {text.loading}
        </span>
      )}
      {load?.kind === 'error' && (
        <span className="grid justify-items-start gap-2" data-testid={`${testId}-error`}>
          <span className="text-sm">{text.error}</span>
          <CanvasButton
            type="button"
            variant="secondary"
            size="sm"
            data-testid={`${testId}-retry`}
            onClick={onRetry}
          >
            {text.retry(label)}
          </CanvasButton>
        </span>
      )}
      {(load === undefined || load.kind === 'ready') && children}
    </div>
  );
}

function PnlValue({ value }: { value: BotPnlValue }) {
  if (value.amount === null) {
    return <span className={VALUE_CLASSES}>{text.noValue}</span>;
  }
  if (value.amount.status === 'UNKNOWN') {
    return (
      <Badge variant="neutral" data-status="UNKNOWN" className={unknownBadgeClasses}>
        {modeMessages.unknown(
          modeMessages.unknownReasons[value.amount.reason] ?? value.amount.reason,
        )}
      </Badge>
    );
  }
  const amount = value.amount.value;
  const sign = value.market === 'PAPER' ? usdSign(amount) : solSign(amount);
  // 261216-web-canvas-fidelity U3 (BR3.12; WebBot): "▲ +US$ 169,76": the arrow and the sign in the text, never the color
  // alone; the arrow is decorative (the sign says it).
  const arrow = sign === 'gain' ? '▲' : sign === 'loss' ? '▼' : null;
  return (
    <span className={cn(VALUE_CLASSES, signColorClasses(sign))} data-sign={sign}>
      {arrow && <span aria-hidden="true">{arrow} </span>}
      {value.market === 'PAPER' ? formatUsd(amount) : formatSol(amount)}
    </span>
  );
}
