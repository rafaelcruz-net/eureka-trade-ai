'use client';

import type { ReactNode } from 'react';
import type { Pnl } from '@/features/real/api';
import type { Load } from '@/features/real/hooks/useLoad';
import {
  formatSignedSol,
  formatSolAmount,
  formatToken,
  isUnknown,
  signOfLamports,
  type Unknown,
} from '@/features/real/money';
import { realMessages as text } from '@/features/real/messages';
import { RealBadge } from '@/features/real/components/RealBadge';
import { RealErrorNotice } from '@/features/real/components/RealErrorNotice';
import { abbreviateMint } from '@/lib/format/format';
import { cn } from '@/lib/utils';
import { CardSection } from '@/components/ui/card';
import {
  dividedListClasses,
  mutedText,
  sectionTitleClasses,
  signColorClasses,
} from '@/components/screen-classes';
import {
  realCardClasses,
  realGridClasses,
  realInsetClasses,
  realValueClasses,
} from '@/features/real/components/real-classes';

/**
 * 261113-trading-real-bot U6 (BR7.2, BR8.2; U6-NFR2.1, U6-NFR7.5; US4.2): the card of the P&L REAL, with fees, in its
 * OWN card with the REAL label. It receives only the P&L REAL; the PAPER card receives only the PAPER one, and nothing
 * adds them. A position without a price shows its cost of purchase with "sem preço", never zero.
 */
export function RealPnlCard({
  load,
  onRetry,
  positionAction,
}: {
  load: Load<Pnl>;
  onRetry: () => void;
  /** 261113-trading-real-bot U7 (BR8.2): an action next to each position ("Definir stop e alvo"). */
  positionAction?: (mint: string) => ReactNode;
}) {
  return (
    // 261206-frontend-redesign U3 (BR3.1): its own Card of the theme with the amber side and the REAL badge in the title.
    <CardSection
      className={realCardClasses}
      aria-labelledby="real-pnl-title"
      aria-busy={load.kind === 'loading'}
      data-testid="real-pnl-card"
    >
      <h2
        id="real-pnl-title"
        className={cn(sectionTitleClasses, 'flex flex-wrap items-center gap-2')}
      >
        {text.pnl.title} <RealBadge testId="real-pnl-badge" />
      </h2>
      <p className={mutedText}>{text.pnl.separated}</p>
      {load.kind === 'loading' && (
        <p role="status" className="my-0" data-testid="real-pnl-loading">
          {text.pnl.loading}
        </p>
      )}
      {load.kind === 'error' && (
        <RealErrorNotice
          error={load.error}
          message={text.pnl.error}
          onRetry={onRetry}
          testId="real-pnl-error"
        />
      )}
      {load.kind === 'ready' && <PnlValues pnl={load.data} positionAction={positionAction} />}
    </CardSection>
  );
}

/**
 * 261210-restyle-v2 U3 (BR3.2): the color of a P&L REAL: --gain above zero, --loss below it, the color of the text at
 * zero and for an unknown value. The sign comes from the one rule of money.ts (signOfLamports) and is always written in
 * the text next to the color ("+" or "-"); no arrow.
 */
export function realPnlColorClasses(value: bigint | Unknown): string {
  if (isUnknown(value)) {
    return 'text-foreground';
  }
  return signColorClasses(signOfLamports(value));
}

function PnlValues({
  pnl,
  positionAction,
}: {
  pnl: Pnl;
  positionAction?: (mint: string) => ReactNode;
}) {
  return (
    <>
      {/* 261210-restyle-v2 U3 (W15 WebReal; BR2.1, BR3.2): the three values in the tiles of the canvas, in JetBrains
          Mono, the realized and the unrealized with the color of their sign. */}
      <dl className={realGridClasses}>
        <div className={realInsetClasses}>
          <dt className="text-sm text-muted-foreground">{text.pnl.realized}</dt>
          <dd
            className={cn(realValueClasses, 'm-0', realPnlColorClasses(pnl.realized))}
            data-testid="real-pnl-realized"
          >
            {formatSignedSol(pnl.realized)}
          </dd>
        </div>
        <div className={realInsetClasses}>
          <dt className="text-sm text-muted-foreground">{text.pnl.unrealized}</dt>
          <dd
            className={cn(realValueClasses, 'm-0', realPnlColorClasses(pnl.unrealized))}
            data-testid="real-pnl-unrealized"
          >
            {isUnknown(pnl.unrealized) ? text.noPrice : formatSignedSol(pnl.unrealized)}
          </dd>
        </div>
        <div className={realInsetClasses}>
          <dt className="text-sm text-muted-foreground">{text.pnl.fees}</dt>
          <dd className={cn(realValueClasses, 'm-0')} data-testid="real-pnl-fees">
            {formatSolAmount(pnl.fees)}
          </dd>
        </div>
      </dl>
      {pnl.positions.length === 0 ? (
        <p className="my-0" data-testid="real-pnl-empty">
          {text.pnl.empty}
        </p>
      ) : (
        <ul className={dividedListClasses} data-testid="real-pnl-positions">
          {pnl.positions.map((position) => (
            <li
              key={position.mint}
              className="py-2 tabular-nums"
              data-testid={`real-pnl-position-${position.mint}`}
            >
              <strong>{text.pnl.position(abbreviateMint(position.mint))}</strong>:{' '}
              <span className={realValueClasses}>{formatToken(position.baseUnits, undefined)}</span>{' '}
              · {text.pnl.cost}{' '}
              <span className={realValueClasses}>{formatSolAmount(position.cost)}</span> ·{' '}
              {text.pnl.value}{' '}
              <span
                className={isUnknown(position.value) ? undefined : realValueClasses}
                data-testid={`real-pnl-position-value-${position.mint}`}
              >
                {formatSolAmount(position.value, text.noPrice)}
              </span>
              {positionAction && <> {positionAction(position.mint)}</>}
            </li>
          ))}
        </ul>
      )}
    </>
  );
}
