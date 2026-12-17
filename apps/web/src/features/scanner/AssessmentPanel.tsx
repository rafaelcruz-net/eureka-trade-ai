'use client';

import { useEffect } from 'react';
import Link from 'next/link';
import type { ScannerRow } from '@/lib/api/guest-api';
import { MarketValueCell } from '@/features/scanner/MarketValueCell';
import { formatUsdCompact } from '@/features/scanner/market-format';
import { TokenDetailPriceChart } from '@/features/scanner/TokenDetailPriceChart';
import { TokenPriceSummary } from '@/features/scanner/TokenPriceSummary';
import { formatClock } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import { Address } from '@/components/Address';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { TokenAvatar } from '@/components/ui/canvas/token-avatar';

const scanner = messages.scanner;
const detail = messages.scanner.tokenDetail;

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
 * The token detail of the scanner (US2.3, US3.1; BR3.9, BR5.2, BR5.4).
 *
 * 261213-canvas-fidelity U2 (BR4.1 to BR4.4, BR4.7): an `aside` always present right after the table (the role
 * `complementary`, never a dialog, no "Fechar"). Without a chosen token it shows only "Escolha um token na lista." and
 * calls nothing, named "Detalhe do token" by the catalog; with one, it is named by the h2 with the symbol. Esc clears
 * the choice (the screen gives the focus back to the row).
 *
 * 261216-web-canvas-fidelity U2 (BR2.10 to BR2.12; Q3 and Q6, decision of the founder; board Scanner): the detail of the
 * board - a card of radius 20 and 24 px, 16 px between its blocks: the avatar (40 px), the h2 of 17 px 700 and the
 * source and time (12 px); the price of 30 px 700 with its change; the chart of 150 px with the interval below it; the
 * four blocks Liquidez, Volume 24h, Holders and Idade on the chip surface (radius 14, 12 px), `dt` 12 px and `dd` mono
 * 14; the address of the token; "Criar bot PAPER com este token" (48 px, a pill, the whole width, 700). The block of the
 * assessment (validation, indicator, scale, decision, version, coverage, time and factors) and the field Risco left
 * the detail; nothing is read for them.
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
    <CanvasCard
      as="section"
      role="complementary"
      aria-labelledby={token ? 'assessment-title' : undefined}
      aria-label={token ? undefined : detail.label}
      className="assessment-panel flex-[1_1_320px] p-6 md:p-6"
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
    </CanvasCard>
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
  const { chain, mint, symbol } = token;
  const price = row?.price;
  return (
    <div className="grid gap-4" data-testid="assessment-detail">
      <header className="flex items-center gap-3">
        <TokenAvatar symbol={symbol} size="lg" />
        <div className="grid min-w-0">
          <h2 id="assessment-title" className={canvasCardTitleClasses}>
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
        </div>
      </header>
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
      <Address value={mint} className="text-xs text-muted-foreground" testId="assessment-mint" />
      {/* BR4.4 (C6): for any token shown, with or without unknown fields; it never classifies the token. */}
      <Link
        href={createBotHref(token)}
        className={cn(canvasButtonVariants({ variant: 'primary', size: 'lg' }), 'min-h-12 w-full')}
        data-testid="assessment-create-bot"
      >
        {detail.createBot}
      </Link>
    </div>
  );
}

/** A field the list no longer has: "desconhecido", never an old value as the current one, never zero. */
function UnknownField({ testId }: { testId: string }) {
  return (
    <span className="text-muted-foreground" data-testid={testId} data-status="UNKNOWN">
      {scanner.unknown}
    </span>
  );
}

/** BR4.2: Liquidez, Volume 24h, Holders and Idade of the line, each with its own test id and status. */
function TokenFields({ row, timeZone }: { row?: ScannerRow; timeZone?: string }) {
  const value = (
    testId: string,
    field: 'liquidity' | 'volume24h' | 'holders' | 'ageMinutes',
    options: { unit?: (formatted: string) => string; format?: (value: string) => string } = {},
  ) =>
    row ? (
      <MarketValueCell value={row[field]} testId={testId} timeZone={timeZone} {...options} />
    ) : (
      <UnknownField testId={testId} />
    );
  const items = [
    {
      label: detail.liquidity,
      node: value('assessment-liquidity', 'liquidity', { format: formatUsdCompact }),
    },
    {
      label: detail.volume24h,
      node: value('assessment-volume', 'volume24h', { format: formatUsdCompact }),
    },
    { label: detail.holders, node: value('assessment-holders', 'holders') },
    { label: detail.age, node: value('assessment-age', 'ageMinutes', { unit: scanner.minutes }) },
  ];
  return (
    <dl className="m-0 grid grid-cols-2 gap-3" data-testid="assessment-fields">
      {items.map((item) => (
        <div key={item.label} className="grid gap-0.5 rounded-inner bg-muted p-3">
          <dt className="text-xs text-muted-foreground">{item.label}</dt>
          <dd className="m-0 font-mono text-sm">{item.node}</dd>
        </div>
      ))}
    </dl>
  );
}
