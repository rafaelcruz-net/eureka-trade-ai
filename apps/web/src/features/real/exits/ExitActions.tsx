'use client';

import Link from 'next/link';
import { useCallback, useEffect, useState, type ReactNode } from 'react';
import { dividedListClasses, mutedText } from '@/components/screen-classes';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { useQuietApi } from '@/lib/api/ApiProvider';
import type { GuestApi } from '@/lib/api/guest-api';
import { exitMessages } from '@/features/real/exits/messages';
import { useExits } from '@/features/real/exits/SaleToSignProvider';

const text = exitMessages.list;

export const WITHDRAW_PATH = '/real/deposito-saque';
export const ORDERS_PATH = '/real/ordens';
/** The only value the parameter `aba` of the orders accepts. */
export const CONDITIONALS_TAB = 'condicionais';

const CONDITIONALS_PAGE = 50;
/** An old open exit may sit behind many ended ones: the pages are followed, up to this many. */
const CONDITIONALS_PAGES = 10;

type CancelSearch = 'searching' | 'found' | 'none' | 'failed';

/** Is there an automatic exit the person can still cancel? */
async function findCancellable(api: GuestApi): Promise<'found' | 'none'> {
  let cursor: string | null = null;
  for (let page = 0; page < CONDITIONALS_PAGES; page++) {
    const found: Awaited<ReturnType<GuestApi['listRealConditionals']>> =
      await api.listRealConditionals({ cursor, limit: CONDITIONALS_PAGE });
    if (found.items.some(({ state }) => state === 'OPEN' || state === 'PENDING_SIGNATURE')) {
      return 'found';
    }
    cursor = found.nextCursor ?? null;
    if (cursor === null) {
      return 'none';
    }
  }
  throw new Error('Too many pages of conditional orders');
}

/**
 * 261229-cadastro-usuario U5 (F5; US3.2, US3.3; NFR5.3, NFR9.3; boards 8 to 10): everything the person can still do
 * without the registration, or with the account blocked (U7). No money moves from here: every item leads to the screen,
 * or to the dialog, that does it.
 *
 * "Ver os seus bots" and "Pedidos sobre os seus dados" are always there. The rest follows the bot wallet, and a failure
 * never becomes "sem saldo" nor hides the withdrawal: it says so and offers "Tentar de novo".
 */
export function ExitActions({ pending = false }: { pending?: boolean }) {
  const api = useQuietApi();
  const { wallet, reloadWallet, sale, search, retrySearch, signature } = useExits();
  const [cancellable, setCancellable] = useState<CancelSearch>('searching');
  const [attempt, setAttempt] = useState(0);
  const settled = wallet.kind === 'ready' || wallet.kind === 'failed';

  useEffect(() => {
    if (!settled) {
      return undefined;
    }
    let active = true;
    setCancellable('searching');
    findCancellable(api).then(
      (found) => active && setCancellable(found),
      () => active && setCancellable('failed'),
    );
    return () => {
      active = false;
    };
  }, [api, settled, attempt]);

  const retry = useCallback(() => {
    setAttempt((count) => count + 1);
    retrySearch();
  }, [retrySearch]);

  // A sale already on the screen stays there even when the next look for one fails.
  const unsure = settled && (cancellable === 'failed' || (search === 'failed' && sale === null));

  return (
    <CanvasCard as="section" aria-labelledby="exit-actions-title" data-testid="exit-actions">
      <h2 id="exit-actions-title" className={canvasCardTitleClasses}>
        {pending ? text.pendingTitle : text.title}
      </h2>
      {wallet.kind === 'failed' && (
        <CanvasNotice variant="warning" role="status" data-testid="exit-wallet-failed">
          <p>{text.walletFailed}</p>
          <button
            type="button"
            className={canvasButtonVariants({
              variant: 'secondary',
              size: 'sm',
              className: 'mt-2',
            })}
            onClick={reloadWallet}
            data-testid="exit-wallet-retry"
          >
            {text.retry}
          </button>
        </CanvasNotice>
      )}
      <ul className={dividedListClasses}>
        {wallet.kind === 'none' && <Action id="no-wallet" copy={text.noWallet} />}
        {settled && <Action id="withdraw" copy={text.withdraw} href={WITHDRAW_PATH} />}
        {wallet.kind === 'ready' && (
          <Action id="liquidate" copy={text.liquidate} href={WITHDRAW_PATH} />
        )}
        {settled && sale !== null && (
          <Action id="sale" copy={text.sale}>
            <button
              type="button"
              className={canvasButtonVariants({ variant: 'secondary', size: 'sm' })}
              onClick={(event) => void signature.openDialog(event.currentTarget)}
              data-testid="exit-sale-action"
            >
              {text.sale.action}
            </button>
          </Action>
        )}
        {settled && cancellable === 'found' && !unsure && (
          <Action id="cancel" copy={text.cancel} href={`${ORDERS_PATH}?aba=${CONDITIONALS_TAB}`} />
        )}
        {unsure && (
          <Action id="orders" copy={text.orders} href={ORDERS_PATH}>
            <button
              type="button"
              className={canvasButtonVariants({ variant: 'quiet', size: 'sm' })}
              onClick={retry}
              data-testid="exit-orders-retry"
            >
              {text.retry}
            </button>
          </Action>
        )}
        <Action
          id="bots"
          copy={{ ...text.bots, body: settled ? text.bots.bodyWithWallet : text.bots.body }}
          href="/bots"
        />
        <Action id="requests" copy={text.requests} href="/conta" />
      </ul>
    </CanvasCard>
  );
}

function Action({
  id,
  copy,
  href,
  children,
}: {
  id: string;
  copy: { title: string; body: string; action?: string };
  href?: string;
  children?: ReactNode;
}) {
  return (
    <li className="flex flex-wrap items-center gap-3 py-3" data-testid={`exit-${id}`}>
      <span className="grid min-w-0 flex-[1_1_220px] gap-0.5">
        <span className="font-semibold">{copy.title}</span>
        <span className={mutedText}>{copy.body}</span>
      </span>
      {children}
      {href !== undefined && (
        <Link
          href={href}
          className={canvasButtonVariants({ variant: 'secondary', size: 'sm' })}
          data-testid={`exit-${id}-link`}
        >
          {copy.action}
          <span className="sr-only">: {copy.title}</span>
        </Link>
      )}
    </li>
  );
}
