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
import { RealErrorNotice } from '@/features/real/components/RealErrorNotice';
import { abbreviateMint } from '@/lib/format/format';
import { cn } from '@/lib/utils';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { dividedListClasses, signColorClasses } from '@/components/screen-classes';
import {
  realGridClasses,
  realInsetClasses,
  realInsetLabelClasses,
  realInsetValueClasses,
  realNoteClasses,
  realValueClasses,
} from '@/features/real/components/real-classes';

/**
 * 261113-trading-real-bot U6 (BR7.2, BR8.2; U6-NFR2.1, U6-NFR7.5; US4.2): the card of the P&L REAL, with fees, in its
 * OWN card. It receives only the P&L REAL; the PAPER card receives only the PAPER one, and nothing adds them. A
 * position without a price shows its cost of purchase with "sem preço", never zero.
 *
 * 261213-canvas-fidelity U4 (BR1.6; founder Q1 and Q7): the card of WebReal: the h2 "P&L REAL (com taxas)" without the
 * badge (the title already says REAL), "Separado do PAPER; os valores nunca são somados." on the same line from
 * 1280 px, no violet side, and the arrow of {@link realPnlArrow} before a gain or a loss.
 *
 * 261216-web-canvas-fidelity U4 (BR4.5; D4-4): the compact card of the canvas (24 px, gap 12), the h2 of 17 px 700,
 * the note on the right from 768 px, the blocks with the label in 12 px and the value in JetBrains Mono with the weight
 * of the text; the positions with "Definir stop e alvo" stay (D4-4).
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
    <CanvasCard
      as="section"
      data-slot="card"
      className="gap-3"
      aria-labelledby="real-pnl-title"
      aria-busy={load.kind === 'loading'}
      data-testid="real-pnl-card"
    >
      <div className="flex flex-wrap items-baseline gap-x-4 gap-y-1">
        <h2 id="real-pnl-title" className={canvasCardTitleClasses}>
          {text.pnl.title}
        </h2>
        <p className={cn(realNoteClasses, 'md:ml-auto')}>{text.pnl.separated}</p>
      </div>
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
    </CanvasCard>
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

/**
 * 261213-canvas-fidelity U4 (BR1.6, NFR15.6; founder Q7): the arrow of a P&L REAL, from the catalog: ▲ for a gain and
 * ▼ for a loss, by the same rule of money.ts (signOfLamports) that gives the color and the "+"/"-" of the text; none at
 * zero and none for an unknown value. The component never compares the value with anything.
 */
export function realPnlArrow(value: bigint | Unknown): string | null {
  if (isUnknown(value)) {
    return null;
  }
  const sign = signOfLamports(value);
  return sign === 'zero' ? null : text.pnl.arrow[sign];
}

/** The hidden arrow before the text of a value (the sign stays written in the text); nothing when there is none. */
function PnlArrow({ value }: { value: bigint | Unknown }) {
  const arrow = realPnlArrow(value);
  return arrow === null ? null : <span aria-hidden="true">{arrow} </span>;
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
          <dt className={realInsetLabelClasses}>{text.pnl.realized}</dt>
          <dd
            className={cn(realInsetValueClasses, realPnlColorClasses(pnl.realized))}
            data-testid="real-pnl-realized"
          >
            <PnlArrow value={pnl.realized} />
            {formatSignedSol(pnl.realized)}
          </dd>
        </div>
        <div className={realInsetClasses}>
          <dt className={realInsetLabelClasses}>{text.pnl.unrealized}</dt>
          <dd
            className={cn(realInsetValueClasses, realPnlColorClasses(pnl.unrealized))}
            data-testid="real-pnl-unrealized"
          >
            <PnlArrow value={pnl.unrealized} />
            {isUnknown(pnl.unrealized) ? text.noPrice : formatSignedSol(pnl.unrealized)}
          </dd>
        </div>
        <div className={realInsetClasses}>
          <dt className={realInsetLabelClasses}>{text.pnl.fees}</dt>
          <dd className={realInsetValueClasses} data-testid="real-pnl-fees">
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
