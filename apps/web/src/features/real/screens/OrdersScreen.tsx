'use client';

import { useCallback, useEffect, useState, type ReactNode } from 'react';
import { abbreviateMint, formatInstant } from '@/lib/format/format';
import { cn } from '@/lib/utils';
import { TableScroll } from '@/components/TableScroll';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { Table } from '@/components/ui/table';
import { textLinkClasses } from '@/components/screen-classes';
import {
  realPanelCompactClasses,
  realSegmentRailClasses,
  realSegmentTabClasses,
  realTableCardClasses,
  realTableClasses,
  realValueClasses,
} from '@/features/real/components/real-classes';
import type { Order, RealError, RealReads } from '@/features/real/api';
import { toRealError } from '@/features/real/api';
import { formatSolAmount, formatToken, isUnknown } from '@/features/real/money';
import { realMessages as text } from '@/features/real/messages';
import { OrderStateBadge } from '@/features/real/components/OrderStateBadge';
import { RealArea } from '@/features/real/components/RealArea';
import { RealErrorNotice } from '@/features/real/components/RealErrorNotice';
import { ConditionalsTab } from '@/features/real/components/ConditionalsTab';
import { FiscalExportPanel } from '@/features/real/components/FiscalExportPanel';

const copy = text.orders;
/** U6-NFR3.6: pages of 20 by cursor (the contract would give 50 by default). */
export const ORDERS_PAGE = 20;
const SOL_MINT = 'So11111111111111111111111111111111111111112';
/** 261213-canvas-fidelity U4 (BR5.3; deviation no. 39): the amounts of the table, aligned to the right. */
const NUMERIC_COLUMNS: readonly string[] = [
  copy.columns.quantity,
  copy.columns.output,
  copy.columns.fee,
];
/**
 * 261213-canvas-fidelity U4 (BR5.3): the headers of WebRealOrdens: upper case, 12 px, 600, muted, spacing of 0.04em;
 * thin lines between the rows (the plain table of the theme). 261216-web-canvas-fidelity U4 (BR4.10, BR4.11): the same
 * table of the REAL as the conditionals (`realTableClasses`).
 */
const ordersTableClasses = realTableClasses;

/**
 * BR8.5: the explorer of the configured network. Mainnet: `https://solscan.io/tx/<signature>`; devnet: the same with
 * `?cluster=devnet`; the local network has no explorer, so no link (null).
 */
export function explorerLink(network: string, signature: string): string | null {
  const base = `https://solscan.io/tx/${encodeURIComponent(signature)}`;
  if (network === 'MAINNET') {
    return base;
  }
  if (network === 'DEVNET') {
    return `${base}?cluster=devnet`;
  }
  return null;
}

function abbreviate(signature: string): string {
  return signature.length <= 12 ? signature : `${signature.slice(0, 6)}…${signature.slice(-6)}`;
}

/** The token of an order is the side that is not SOL: the output of a buy, the input of a sale. */
function tokenOf(order: Order) {
  return order.side === 'BUY' ? (order.output ?? order.input) : order.input;
}

function amountText(amount: {
  mint: string;
  baseUnits: bigint;
  decimals: number | undefined;
}): string {
  return amount.mint === SOL_MINT
    ? formatSolAmount(amount.baseUnits)
    : formatToken(amount.baseUnits, amount.decimals);
}

/**
 * 261113-trading-real-bot U6, R5 `/real/ordens` (US4.1, US8.3; BR8.4 to BR8.7; S26 to S29, S37): the REAL orders,
 * newest first, 20 per page by cursor; each with its state in text and icon, the signature with the link of the
 * explorer of the network (none on the local network), the dates in the time zone of the browser and the amounts with
 * the decimals of their mint. Below 768 px the table becomes cards.
 *
 * 261213-canvas-fidelity U4 (BR5.1 to BR5.6; WebRealOrdens; founder Q1): the h1 "Ordens" with the REAL badge of the
 * shell, the state in text only (no glyph), the table in a card of the artboard without the violet side, and the export
 * below the tabs (deviation no. 40). The reads do not change.
 */
export function OrdersScreen({ timeZone, newKey }: { timeZone?: string; newKey?: () => string }) {
  return (
    <RealArea origin="/real/ordens" title={copy.title} titleId="real-orders-title">
      {({ wallet, reads, api }) => (
        <>
          <OrdersTabs
            orders={<OrdersList reads={reads} network={wallet.network} timeZone={timeZone} />}
            conditionals={<ConditionalsTab api={api} timeZone={timeZone} newKey={newKey} />}
          />
          <FiscalExportPanel api={api} timeZone={timeZone} />
        </>
      )}
    </RealArea>
  );
}

export type OrdersTab = 'orders' | 'conditionals';

/**
 * 261113-trading-real-bot U7 (BR8.3): the tabs "Ordens" and "Condicionais"; the arrows move between them, the selected
 * one is said in text (aria-selected) and the other panel is not rendered.
 */
export function OrdersTabs({
  orders,
  conditionals,
  initialTab = 'orders',
}: {
  orders: ReactNode;
  conditionals: ReactNode;
  /** 261229-cadastro-usuario U5: the tab open first. */
  initialTab?: OrdersTab;
}) {
  const [tab, setTab] = useState<OrdersTab>(initialTab);
  const tabs: Array<[OrdersTab, string]> = [
    ['orders', text.exits.ordersTab],
    ['conditionals', text.exits.tab],
  ];
  return (
    // 261206-frontend-redesign U3 (BR3.6, decision Q1): the same own tabs (roles, aria-selected, arrows, data-testid)
    // with the classes of the theme.
    //
    // 261210-restyle-v2 U3 (W20 WebRealOrdens; BR2.5): the tabs in the segmented rail of the canvas; the selected one
    // takes the card surface and a border, and says it in aria-selected.
    //
    // 261216-web-canvas-fidelity U4 (BR4.10): the rail of the canvas (segmentedGroupClasses) and the tabs of the board:
    // 40 px, 0 18 px, the other one in the support color, the selected one on the active segment WITHOUT border nor
    // shadow, still said by aria-selected; the roles, the arrows and the data-testid of today.
    <div className="grid gap-5">
      <div
        role="tablist"
        aria-label={copy.tabsLabel}
        className={realSegmentRailClasses}
        data-testid="real-orders-tabs"
      >
        {tabs.map(([id, label]) => (
          <button
            key={id}
            id={`real-orders-tab-${id}`}
            type="button"
            role="tab"
            className={realSegmentTabClasses}
            aria-selected={tab === id}
            aria-controls={`real-orders-panel-${id}`}
            tabIndex={tab === id ? 0 : -1}
            onClick={() => setTab(id)}
            onKeyDown={(event) => {
              if (event.key === 'ArrowRight' || event.key === 'ArrowLeft') {
                setTab(tab === 'orders' ? 'conditionals' : 'orders');
              }
            }}
            data-testid={`real-orders-tab-${id}`}
          >
            {label}
          </button>
        ))}
      </div>
      <div
        role="tabpanel"
        id={`real-orders-panel-${tab}`}
        aria-labelledby={`real-orders-tab-${tab}`}
        data-testid={`real-orders-panel-${tab}`}
      >
        {tab === 'orders' ? orders : conditionals}
      </div>
    </div>
  );
}

type ListState =
  | { kind: 'loading' }
  | { kind: 'error'; error: RealError }
  | {
      kind: 'ready';
      items: Order[];
      nextCursor: string | null;
      loadingMore: boolean;
      moreError: RealError | null;
    };

export function OrdersList({
  reads,
  network,
  timeZone,
}: {
  reads: Pick<RealReads, 'orders'>;
  network: string;
  timeZone?: string;
}) {
  const [state, setState] = useState<ListState>({ kind: 'loading' });

  const first = useCallback(() => {
    setState({ kind: 'loading' });
    reads.orders({ limit: ORDERS_PAGE }).then(
      (page) =>
        setState({
          kind: 'ready',
          items: page.items,
          nextCursor: page.nextCursor,
          loadingMore: false,
          moreError: null,
        }),
      (failure: unknown) => setState({ kind: 'error', error: toRealError(failure) }),
    );
  }, [reads]);
  useEffect(first, [first]);

  function more() {
    if (state.kind !== 'ready' || !state.nextCursor || state.loadingMore) {
      return;
    }
    const current = state;
    setState({ ...current, loadingMore: true, moreError: null });
    reads.orders({ limit: ORDERS_PAGE, cursor: current.nextCursor }).then(
      (page) =>
        setState({
          kind: 'ready',
          items: [...current.items, ...page.items],
          nextCursor: page.nextCursor,
          loadingMore: false,
          moreError: null,
        }),
      (failure: unknown) =>
        setState({ ...current, loadingMore: false, moreError: toRealError(failure) }),
    );
  }

  if (state.kind === 'loading') {
    return (
      <p role="status" className="my-0" data-testid="real-orders-loading">
        {copy.loading}
      </p>
    );
  }
  if (state.kind === 'error') {
    return (
      <RealErrorNotice
        error={state.error}
        message={copy.error}
        onRetry={first}
        testId="real-orders-error"
      />
    );
  }
  if (state.items.length === 0) {
    return (
      <p className="my-0" data-testid="real-orders-empty">
        {copy.empty}
      </p>
    );
  }
  return (
    // 261206-frontend-redesign U3 (BR3.7): the two forms of today, switched at the same 767 px break by Tailwind classes:
    // from 768 px (md) the table inside its own scroll region, below it the cards. Only one is shown at a time.
    <div className="grid gap-3">
      {/* 261210-restyle-v2 U3 (W20; BR2.5, BR5.2): the table on the card surface of the canvas.
          261213-canvas-fidelity U4 (BR5.3, BR6.3): the card of WebRealOrdens (radius of 20 px, padding of 8 by 12 px,
          the line of the theme from TableScroll), without the violet side; the region named "Tabela de ordens REAL". */}
      <TableScroll
        label={copy.tableLabel}
        testId="real-orders-scroll"
        className={cn('hidden md:block', realTableCardClasses)}
      >
        <Table className={ordersTableClasses} data-testid="real-orders-table">
          <thead>
            <tr>
              {Object.values(copy.columns).map((column) => (
                <th
                  key={column}
                  scope="col"
                  className={NUMERIC_COLUMNS.includes(column) ? 'text-right' : undefined}
                >
                  {column}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {state.items.map((order) => (
              <tr key={order.id} data-testid={`real-order-row-${order.id}`}>
                <OrderCells order={order} network={network} timeZone={timeZone} variant="row" />
              </tr>
            ))}
          </tbody>
        </Table>
      </TableScroll>
      <ul className="my-0 grid list-none gap-2 p-0 md:hidden" data-testid="real-orders-cards">
        {state.items.map((order) => (
          <li
            key={order.id}
            className={cn(realPanelCompactClasses, 'gap-1')}
            data-testid={`real-order-card-${order.id}`}
          >
            <dl className="my-0 grid gap-1.5">
              <OrderCells order={order} network={network} timeZone={timeZone} variant="card" />
            </dl>
          </li>
        ))}
      </ul>
      {state.moreError && (
        <RealErrorNotice
          error={state.moreError}
          message={copy.error}
          onRetry={more}
          testId="real-orders-more-error"
        />
      )}
      {state.nextCursor && (
        <button
          type="button"
          className={cn(canvasButtonVariants({ variant: 'secondary' }), 'justify-self-start')}
          disabled={state.loadingMore}
          onClick={more}
          data-testid="real-orders-more"
        >
          {state.loadingMore ? text.loading : copy.more}
        </button>
      )}
    </div>
  );
}

/** The cells of one order, as table cells or as the definitions of a card. */
function OrderCells({
  order,
  network,
  timeZone,
  variant,
}: {
  order: Order;
  network: string;
  timeZone?: string;
  variant: 'row' | 'card';
}) {
  const token = tokenOf(order);
  const link = order.txSignature ? explorerLink(network, order.txSignature) : null;
  const reserved =
    order.side === 'BUY' && order.input.mint === SOL_MINT ? order.input.baseUnits : undefined;
  // 261210-restyle-v2 U3 (W20; BR2.1): the amounts in JetBrains Mono (a missing one keeps the font of the text).
  // 261213-canvas-fidelity U4 (BR5.3): in the table, JetBrains Mono of 13 px.
  const mono = (value: string) => (
    <span className={cn(realValueClasses, variant === 'row' && 'text-[0.8125rem]')}>{value}</span>
  );
  // 261216-web-canvas-fidelity U4 (BR4.10; D4-9): the order of WebRealOrdens, "Lado" before "Token", in the header and
  // in the cells of the row and of the card; the side in 600; the token still the mint 4 + 4 (no symbol in the API).
  const cells: Array<[string, React.ReactNode]> = [
    [copy.columns.date, formatInstant(order.createdAt, timeZone)],
    [
      copy.columns.side,
      <span key="side" className="font-semibold">
        {copy.sides[order.side] ?? order.side}
      </span>,
    ],
    [copy.columns.token, abbreviateMint(token.mint)],
    [copy.columns.quantity, mono(amountText(order.input))],
    [copy.columns.output, order.output ? mono(amountText(order.output)) : text.noData],
    [copy.columns.fee, isUnknown(order.fee) ? text.noData : mono(formatSolAmount(order.fee))],
    [
      copy.columns.state,
      <OrderStateBadge
        key="state"
        state={order.state}
        reservedLamports={reserved}
        testId={`real-order-${variant}-state-${order.id}`}
      />,
    ],
    [
      copy.columns.transaction,
      order.txSignature ? (
        link ? (
          <a
            key="tx"
            href={link}
            target="_blank"
            rel="noopener noreferrer"
            aria-label={copy.seeLabel(abbreviate(order.txSignature))}
            className={textLinkClasses}
            data-testid={`real-order-${variant}-link-${order.id}`}
          >
            ↗ {copy.see}
          </a>
        ) : (
          <span
            key="tx"
            className="font-mono"
            data-testid={`real-order-${variant}-signature-${order.id}`}
          >
            {abbreviate(order.txSignature)}
          </span>
        )
      ) : (
        copy.noTransaction
      ),
    ],
  ];
  if (variant === 'row') {
    return (
      <>
        {cells.map(([label, value]) => (
          <td key={label} className={NUMERIC_COLUMNS.includes(label) ? 'text-right' : undefined}>
            {value}
          </td>
        ))}
      </>
    );
  }
  return (
    <>
      {cells.map(([label, value]) => (
        <div key={label} className="grid grid-cols-[minmax(0,8rem)_minmax(0,1fr)] gap-2">
          <dt className="text-sm text-muted-foreground">{label}</dt>
          <dd className="m-0 min-w-0 tabular-nums">{value}</dd>
        </div>
      ))}
    </>
  );
}
