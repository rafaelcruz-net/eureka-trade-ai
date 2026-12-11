'use client';

import { useCallback, useEffect, useState } from 'react';
import { useApi } from '@/lib/api/ApiProvider';
import type { PaperTrade } from '@/lib/api/guest-api';
import { formatDecimal, formatInstant } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import { TableScroll } from '@/components/TableScroll';
import { noticeClasses, plainTableClasses, subTitleClasses } from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { Table } from '@/components/ui/table';
import { cn } from '@/lib/utils';

const text = messages.pnl;

type Load = { kind: 'loading' } | { kind: 'error' } | { kind: 'ready'; trades: PaperTrade[] };

function decimal(value: string | undefined): string {
  return value === undefined ? '—' : formatDecimal(value);
}

/**
 * The operations of one bot (AC4.10.3, BR3.4, BR10.2), each once, with the requested and filled quantity, the
 * reference, quoted and fill prices and the versions of the policy and of the limits. A component for the bot screen
 * of U5; it only reads.
 */
export function BotTradesTable({ botId, timeZone }: { botId: string; timeZone?: string }) {
  const api = useApi();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });

  const fetchTrades = useCallback(async () => {
    setLoad({ kind: 'loading' });
    try {
      const page = await api.listBotTrades(botId, { limit: 50 });
      setLoad({ kind: 'ready', trades: page.items });
    } catch {
      setLoad({ kind: 'error' });
    }
  }, [api, botId]);

  useEffect(() => {
    void fetchTrades();
  }, [fetchTrades]);

  return (
    // 261206-frontend-redesign U2 (W7): a block of the part "Atividade" of the bot screen, so its title is an h3.
    <section
      aria-labelledby={`trades-title-${botId}`}
      data-testid="bot-trades"
      className="grid min-w-0 gap-2"
    >
      <h3
        id={`trades-title-${botId}`}
        className={cn(subTitleClasses, 'flex flex-wrap items-center gap-2')}
      >
        {/* 261210-restyle-v2 U2 (BR6.4): the label of the mode is the `paper` badge. */}
        {text.tradesTitle} <Badge variant="paper">{text.paperLabel}</Badge>
      </h3>
      {load.kind === 'loading' && (
        <p role="status" className="my-0 text-sm" data-testid="bot-trades-loading">
          {text.tradesLoading}
        </p>
      )}
      {load.kind === 'error' && (
        <p role="alert" className={noticeClasses('destructive')} data-testid="bot-trades-error">
          {text.tradesError}
        </p>
      )}
      {load.kind === 'ready' && load.trades.length === 0 && (
        <p className="my-0 text-sm" data-testid="bot-trades-empty">
          {text.tradesEmpty}
        </p>
      )}
      {load.kind === 'ready' && load.trades.length > 0 && (
        <TableScroll label={text.tradesTitle} testId="bot-trades-scroll">
          <Table data-testid="bot-trades-table" className={cn(plainTableClasses, 'min-w-[56rem]')}>
            <caption className="sr-only">{text.tradesTitle}</caption>
            <thead>
              <tr>
                <th scope="col">{text.tradeColumns.time}</th>
                <th scope="col">{text.tradeColumns.side}</th>
                <th scope="col">{text.tradeColumns.status}</th>
                <th scope="col">{text.tradeColumns.requested}</th>
                <th scope="col">{text.tradeColumns.filled}</th>
                <th scope="col">{text.tradeColumns.reference}</th>
                <th scope="col">{text.tradeColumns.quoted}</th>
                <th scope="col">{text.tradeColumns.fill}</th>
                <th scope="col">{text.tradeColumns.versions}</th>
              </tr>
            </thead>
            <tbody>
              {load.trades.map((trade) => (
                <tr key={trade.orderId} data-testid={`bot-trade-${trade.orderId}`}>
                  <td>{formatInstant(trade.filledAt ?? trade.createdAt, timeZone)}</td>
                  <td>{text.sides[trade.side] ?? trade.side}</td>
                  <td>
                    {text.statuses[trade.status] ?? trade.status}
                    {trade.notFilledReason && (
                      <span className="text-muted-foreground">
                        {' '}
                        ({text.notFilledReasons[trade.notFilledReason] ?? trade.notFilledReason})
                      </span>
                    )}
                  </td>
                  <td>{formatDecimal(trade.requestedQuantity)}</td>
                  <td>{decimal(trade.filledQuantity)}</td>
                  <td>{decimal(trade.referencePrice)}</td>
                  <td>{decimal(trade.quotedPrice)}</td>
                  <td>{decimal(trade.fillPrice)}</td>
                  <td>
                    {text.versions(trade.simulationPolicyVersion ?? '—', trade.limitsVersion)}
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        </TableScroll>
      )}
    </section>
  );
}
