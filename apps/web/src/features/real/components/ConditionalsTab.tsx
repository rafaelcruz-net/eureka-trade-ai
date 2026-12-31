'use client';

import { useEffect, useRef, useState } from 'react';
import type { GuestApi } from '@/lib/api/guest-api';
import { abbreviateMint, formatInstant } from '@/lib/format/format';
import { cn } from '@/lib/utils';
import { TableScroll } from '@/components/TableScroll';
import { Badge, type BadgeVariant } from '@/components/ui/badge';
import { CardSection } from '@/components/ui/card';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { Table } from '@/components/ui/table';
import { noticeClasses } from '@/components/screen-classes';
import { realTableCardClasses, realTableClasses } from '@/features/real/components/real-classes';
import { useLiveChannel } from '@/features/live/LiveChannelProvider';
import { realCall } from '@/features/real/api';
import { showUsd, toConditional, type Conditional } from '@/features/real/conditionals';
import { exitMessages } from '@/features/real/exits/messages';
import { useLoad } from '@/features/real/hooks/useLoad';
import { useMoneyAction } from '@/features/real/hooks/useMoneyAction';
import { useTracking } from '@/features/real/hooks/useTracking';
import { realMessages as text } from '@/features/real/messages';
import { MoneyConfirmDialog } from '@/features/real/components/MoneyConfirmDialog';
import { RealErrorNotice } from '@/features/real/components/RealErrorNotice';

const copy = text.exits;

const isCancelling = (item: Conditional) => item.state === 'CANCELLING';

/** The seven states of a conditional exit of the catalog (`realMessages.exits.states`). */
export type ConditionalState =
  | 'PENDING_SIGNATURE'
  | 'OPEN'
  | 'FILLED'
  | 'CANCELLING'
  | 'CANCELLED'
  | 'EXPIRED'
  | 'FAILED';

/**
 * 261216-web-canvas-fidelity U4 (BR4.11; Q11): one fixed variant of the badge per state of a conditional exit, with
 * the meaning each color has in the whole site: waiting or in progress is `warning`, filled is `success`, failed is
 * `error`, cancelled or expired is `neutral`. The text of the state is always written in the badge (never the color
 * alone). A state of the union without an entry fails `tsc`; a value outside it is `neutral`.
 */
export const CONDITIONAL_STATE_VARIANTS: Record<ConditionalState, BadgeVariant> = {
  PENDING_SIGNATURE: 'warning',
  OPEN: 'warning',
  CANCELLING: 'warning',
  FILLED: 'success',
  FAILED: 'error',
  CANCELLED: 'neutral',
  EXPIRED: 'neutral',
};

/** The variant of the badge of a state of a conditional exit; a value outside the map is `neutral`. */
export function conditionalStateVariant(state: string): BadgeVariant {
  return Object.hasOwn(CONDITIONAL_STATE_VARIANTS, state)
    ? CONDITIONAL_STATE_VARIANTS[state as ConditionalState]
    : 'neutral';
}

/**
 * 261113-trading-real-bot U7, the tab "Condicionais" of `/real/ordens` (BR8.3, BR6.7, S48): the conditional exits of the
 * person with their state in TEXT ("Aguardando assinatura", "Aberta", "Preenchida", "Cancelando", "Cancelada",
 * "Expirada", "Falhou"), the leg that filled, and the cancellation by the person with its confirmation. When the
 * automatic cancellation is stalled for 15 minutes the notice of BR6.7 says the support was told and the free SOL can
 * still be withdrawn. A change of state on the live channel ({@code real.conditional.state}) reads the list again.
 *
 * 261216-web-canvas-fidelity U4 (BR4.11; AC4.5.1): the same table as the orders: the card of radius 20 with 8 by 12 px,
 * the header in upper case 12 px 600 muted, the thin lines between the rows, and the state in the badge of the kit with
 * the text of today. The columns, "Cancelar saída" (secondary) and the data-testid stay.
 */
export function ConditionalsTab({
  api,
  timeZone,
  newKey,
  followCancelling = false,
}: {
  api: GuestApi;
  timeZone?: string;
  newKey?: () => string;
  /**
   * 261229-cadastro-usuario U5 (F7 item 2; PD-4): where there is no live channel, an exit being cancelled is followed by
   * reading the list again every 3 s, for 2 minutes at most.
   */
  followCancelling?: boolean;
}) {
  const read = () =>
    realCall(() => api.listRealConditionals({ limit: 20 })).then((page) =>
      page.items.map(toConditional),
    );
  const list = useLoad(read);
  const { subscribe } = useLiveChannel();
  const reload = list.reload;
  useEffect(() => subscribe('real.conditional.state', () => reload()), [subscribe, reload]);

  const { tracking, start, stop } = useTracking(read, (items) => !items.some(isCancelling));
  const followed = useRef<Conditional[] | null>(null);
  const known = list.load.kind === 'ready' ? list.load.data : null;
  useEffect(() => {
    // A list the following itself brought does not start it again; the 2 minutes count from the cancellation.
    if (!followCancelling || known === null || known === followed.current) {
      return;
    }
    if (known.some(isCancelling)) {
      start();
    } else {
      stop();
    }
  }, [followCancelling, known, start, stop]);
  const latest = tracking.kind === 'idle' ? null : tracking.latest;
  const show = list.set;
  useEffect(() => {
    if (latest !== null) {
      followed.current = latest;
      show(latest);
    }
  }, [latest, show]);

  if (list.load.kind === 'loading') {
    return (
      <p role="status" className="my-0">
        {copy.loading}
      </p>
    );
  }
  if (list.load.kind === 'error') {
    return (
      <RealErrorNotice
        error={list.load.error}
        onRetry={list.reload}
        testId="real-exits-list-error"
      />
    );
  }
  const items = list.load.data;
  return (
    // 261206-frontend-redesign U3 (BR3.7): the table of the conditionals inside its own scroll region (TableScroll), with
    // the native thead/tbody/tr/td that the specs read and the look of the theme.
    //
    // 261210-restyle-v2 U3 (W20; BR2.5): the list in a REAL card of the canvas (the same section, role and test id).
    <CardSection
      aria-label={copy.tab}
      className={cn(
        'flex min-w-0 flex-col gap-3 border border-border text-card-foreground [overflow-wrap:anywhere]',
        realTableCardClasses,
        // The CardSection adds the 20/24 px of the shared card; the 8 by 12 px of the board win at every width.
        'md:px-3 md:py-2',
      )}
      data-testid="real-exits-list"
    >
      {items.some((item) => item.needsUserCancellation) && (
        <p role="alert" className={noticeClasses('warning')} data-testid="real-exits-stalled">
          {copy.stalled}
        </p>
      )}
      {tracking.kind === 'timeout' && items.some(isCancelling) && (
        <div
          role="status"
          className={noticeClasses('warning')}
          data-testid="real-exits-still-cancelling"
        >
          <p>{exitMessages.orders.cancelling}</p>
          <button
            type="button"
            className={canvasButtonVariants({ variant: 'secondary', size: 'sm' })}
            onClick={list.reload}
            data-testid="real-exits-refresh"
          >
            {exitMessages.orders.refresh}
          </button>
        </div>
      )}
      {items.length === 0 ? (
        <p className="my-0 py-2" data-testid="real-exits-empty">
          {copy.empty}
        </p>
      ) : (
        <TableScroll label={copy.tab} testId="real-exits-scroll" className="rounded-none border-0">
          <Table className={realTableClasses}>
            <thead>
              <tr>
                <th scope="col">{copy.columns.date}</th>
                <th scope="col">{copy.columns.token}</th>
                <th scope="col">{copy.columns.kind}</th>
                <th scope="col">{copy.columns.prices}</th>
                <th scope="col">{copy.columns.state}</th>
                <th scope="col">
                  <span className="sr-only">{copy.cancel}</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {items.map((item) => (
                <ConditionalRow
                  key={item.id}
                  api={api}
                  item={item}
                  timeZone={timeZone}
                  newKey={newKey}
                  onChanged={(changed) =>
                    list.set(items.map((other) => (other.id === changed.id ? changed : other)))
                  }
                />
              ))}
            </tbody>
          </Table>
        </TableScroll>
      )}
    </CardSection>
  );
}

function ConditionalRow({
  api,
  item,
  timeZone,
  newKey,
  onChanged,
}: {
  api: GuestApi;
  item: Conditional;
  timeZone?: string;
  newKey?: () => string;
  onChanged: (conditional: Conditional) => void;
}) {
  const [confirming, setConfirming] = useState(false);
  const opener = useRef<HTMLButtonElement>(null);
  const cancel = useMoneyAction(
    (_: { id: string }, key: string) =>
      realCall(() => api.cancelRealConditional(item.id, key)).then(toConditional),
    { newKey },
  );
  const cancellable = item.state === 'PENDING_SIGNATURE' || item.state === 'OPEN';
  const prices = [item.stopPriceUsd, item.takeProfitPriceUsd]
    .map((price) => (price ? showUsd(price) : '—'))
    .join(' / ');
  const state =
    (copy.states[item.state] ?? item.state) +
    (item.state === 'FILLED' && item.filledSide
      ? ` ${copy.filledSides[item.filledSide] ?? ''}`
      : '');

  async function confirm() {
    const changed = await cancel.submit({ id: item.id });
    if (changed) {
      setConfirming(false);
      onChanged(changed);
    }
  }

  return (
    <tr data-testid={`real-exits-row-${item.id}`}>
      <td>{formatInstant(item.createdAt, timeZone)}</td>
      <td>{abbreviateMint(item.mint)}</td>
      <td>{copy.kinds[item.kind] ?? item.kind}</td>
      <td>{prices}</td>
      <td data-testid={`real-exits-state-${item.id}`}>
        <Badge
          variant={conditionalStateVariant(item.state)}
          className="whitespace-normal"
          data-testid={`real-exits-state-badge-${item.id}`}
        >
          {state}
        </Badge>
      </td>
      <td>
        {cancellable && (
          <button
            ref={opener}
            type="button"
            className={canvasButtonVariants({ variant: 'secondary', size: 'sm' })}
            onClick={() => setConfirming(true)}
            data-testid={`real-exits-cancel-${item.id}`}
          >
            {copy.cancel}
          </button>
        )}
        {!confirming && cancel.state.kind === 'error' && (
          <RealErrorNotice
            error={cancel.state.error}
            testId={`real-exits-cancel-error-${item.id}`}
          />
        )}
        {confirming && (
          <MoneyConfirmDialog
            title={copy.cancelTitle}
            effect={copy.cancelEffect}
            action={cancel}
            onConfirm={() => void confirm()}
            onClose={() => {
              cancel.reset();
              setConfirming(false);
            }}
            returnFocusTo={opener.current}
            onRetry={() => void cancel.retry().then((changed) => changed && onChanged(changed))}
            testId="real-exits-cancel-confirm"
          />
        )}
      </td>
    </tr>
  );
}
