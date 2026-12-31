'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { useApi } from '@/lib/api/ApiProvider';
import { useSession } from '@/features/auth/SessionProvider';
import type { LedgerEntry, ReconciliationResult } from '@/lib/api/guest-api';
import { formatClock, formatDayTime } from '@/lib/format/format';
import { CanvasButton } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { Badge } from '@/components/ui/badge';
import { signColorClasses } from '@/components/screen-classes';
import { cn } from '@/lib/utils';
import { formatUsd, usdSign } from '@/features/pnl/money-format';
import { modeMessages } from '@/features/pnl/mode-messages';
import { addDays, todayIn } from '@/features/pnl/period';

const text = modeMessages.screen;
const PAGE = 20;

type Entries =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'ready'; entries: LedgerEntry[]; nextCursor: string | null };

type Reconciliation =
  | { kind: 'loading' }
  | { kind: 'unknown' }
  | { kind: 'ready'; result: ReconciliationResult };

/** "hoje 21:10", "ontem 22:15" or "dd/mm HH:MM", in the time zone of the person. */
export function whenText(iso: string, timeZone: string, now: Date): string {
  const day = todayIn(timeZone, new Date(iso));
  const today = todayIn(timeZone, now);
  const clock = formatClock(new Date(iso), timeZone);
  if (day === today) {
    return text.today(clock);
  }
  if (day === addDays(today, -1)) {
    return text.yesterday(clock);
  }
  return formatDayTime(iso, timeZone);
}

/** "Compra PAPER · TOKEN A · Descoberta automática": the type, the symbol (or "desconhecido") and the bot. */
export function whatText(entry: LedgerEntry, botNames: ReadonlyMap<string, string>): string {
  const parts = [text.entry[entry.type] ?? entry.type];
  if (entry.tokenSymbol) {
    parts.push(entry.tokenSymbol.kind === 'KNOWN' ? entry.tokenSymbol.symbol : text.unknown);
  }
  parts.push(botNames.get(entry.botId) ?? text.deletedBot);
  return parts.join(' · ');
}

/**
 * 261216-web-canvas-fidelity U3 (F8; BR3.15, BR3.20; Q6; board WebPnl): "Ledger e conciliação". The state of the last
 * reconciliation in the badge of the canvas (Conciliado, Divergente, or "desconhecido" when it could not be read, never
 * "Conciliado"), and the list "quando · o que · valor" of the PAPER ledger, newest first, with "Ver mais" for the next
 * page (D3-6). The name of the bot comes from the names the screen already read; a bot that is not there is "Bot
 * excluído". "Verificar agora" and the hypotheses are gone (Q6). Read once; the reads stop when the screen leaves.
 */
export function PaperLedger({
  timeZone,
  now,
  botNames,
}: {
  timeZone: string;
  now: () => Date;
  botNames: ReadonlyMap<string, string>;
}) {
  const api = useApi();
  // 261229-cadastro-usuario U5 (F1 item 2): nothing is read while the session is still being checked.
  const checking = useSession().status === 'checking';
  const [entries, setEntries] = useState<Entries>({ kind: 'loading' });
  const [reconciliation, setReconciliation] = useState<Reconciliation>({ kind: 'loading' });
  const controller = useRef<AbortController | null>(null);

  const fetchPage = useCallback(
    async (cursor: string | null, previous: LedgerEntry[]) => {
      const signal = controller.current?.signal;
      try {
        const page = await api.listLedger({ cursor, limit: PAGE }, { signal });
        setEntries({
          kind: 'ready',
          entries: [...previous, ...page.items],
          nextCursor: page.nextCursor ?? null,
        });
      } catch {
        if (!signal?.aborted) {
          setEntries({ kind: 'error' });
        }
      }
    },
    [api],
  );

  useEffect(() => {
    if (checking) {
      return undefined;
    }
    controller.current = new AbortController();
    void fetchPage(null, []);
    api.getReconciliation().then(
      (result) => setReconciliation({ kind: 'ready', result }),
      () => setReconciliation({ kind: 'unknown' }),
    );
    return () => controller.current?.abort();
  }, [api, checking, fetchPage]);

  return (
    <CanvasCard
      as="section"
      aria-labelledby="pnl-ledger-section-title"
      data-testid="pnl-ledger-section"
    >
      <div className="flex flex-wrap items-center gap-3">
        <h2 id="pnl-ledger-section-title" className={canvasCardTitleClasses}>
          {modeMessages.ledgerSection}
        </h2>
        <ReconciliationBadge state={reconciliation} />
      </div>
      {entries.kind === 'loading' && (
        <p role="status" className="my-0 text-sm" data-testid="ledger-loading">
          {text.ledgerLoading}
        </p>
      )}
      {entries.kind === 'error' && (
        <p role="alert" className="my-0 text-sm text-destructive" data-testid="ledger-error">
          {text.ledgerError}
        </p>
      )}
      {entries.kind === 'ready' && entries.entries.length === 0 && (
        <p className="my-0 text-sm text-muted-foreground" data-testid="ledger-empty">
          {text.ledgerEmpty}
        </p>
      )}
      {entries.kind === 'ready' && entries.entries.length > 0 && (
        <ul
          aria-label={text.ledgerList}
          className="m-0 flex list-none flex-col p-0"
          data-testid="ledger-entries"
        >
          {entries.entries.map((entry) => {
            const sign = usdSign(entry.amount);
            return (
              <li
                key={entry.entryId}
                data-testid={`ledger-entry-${entry.entryId}`}
                className="flex flex-wrap gap-3 border-t border-divider py-3 text-sm"
              >
                <time dateTime={entry.createdAt} className="min-w-[120px] text-muted-foreground">
                  {whenText(entry.createdAt, timeZone, now())}
                </time>
                <span
                  className="min-w-0 flex-[1_1_240px]"
                  data-testid={`ledger-what-${entry.entryId}`}
                >
                  {whatText(entry, botNames)}
                </span>
                <span
                  className={cn(
                    'font-mono text-support tabular-nums',
                    sign === 'gain' ? signColorClasses(sign) : 'text-text-secondary',
                  )}
                  data-testid={`ledger-amount-${entry.entryId}`}
                  data-sign={sign}
                >
                  {formatUsd(entry.amount)}
                </span>
              </li>
            );
          })}
        </ul>
      )}
      {entries.kind === 'ready' && entries.nextCursor && (
        <div>
          <CanvasButton
            type="button"
            variant="secondary"
            data-testid="ledger-more"
            onClick={() => void fetchPage(entries.nextCursor, entries.entries)}
          >
            {text.ledgerMore}
          </CanvasButton>
        </div>
      )}
    </CanvasCard>
  );
}

/** The state of the last reconciliation, in text (never a color alone); unknown is never "Conciliado". */
function ReconciliationBadge({ state }: { state: Reconciliation }) {
  if (state.kind === 'loading') {
    return null;
  }
  if (state.kind === 'unknown') {
    return (
      <Badge
        variant="neutral"
        className="ml-auto"
        data-testid="reconciliation-unknown"
        data-status="UNKNOWN"
      >
        {text.reconciliationUnknown}
      </Badge>
    );
  }
  const status = state.result.status;
  if (status === 'DIVERGENT') {
    return (
      <Badge variant="error" className="ml-auto" data-testid="reconciliation-divergent">
        {text.divergent}
      </Badge>
    );
  }
  if (status === 'PENDING') {
    return (
      <Badge variant="neutral" className="ml-auto" data-testid="reconciliation-pending">
        {text.pending}
      </Badge>
    );
  }
  return (
    <Badge variant="success" className="ml-auto" data-testid="reconciliation-ok">
      {text.reconciled}
    </Badge>
  );
}
