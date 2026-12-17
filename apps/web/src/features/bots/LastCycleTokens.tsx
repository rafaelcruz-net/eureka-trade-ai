'use client';

import { useCallback, useEffect, useState } from 'react';
import { useApi } from '@/lib/api/ApiProvider';
import type { LastCycleField, LastCycleSelection } from '@/lib/api/guest-api';
import { abbreviateMint, formatClock, formatDecimal, formatInstant } from '@/lib/format/format';
import { TableScroll } from '@/components/TableScroll';
import { unknownBadgeClasses } from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { CanvasButton } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { CanvasNotice } from '@/components/ui/canvas/notice';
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
import { isUnauthenticated } from '@/features/bots/errors';
import { botMessages } from '@/features/bots/messages';

const text = botMessages.discovery;
const LINE = 'my-0 text-support text-muted-foreground';

type Load = { kind: 'loading' } | { kind: 'error' } | { kind: 'ready'; cycle: LastCycleSelection };

/**
 * The tokens of the last cycle of a bot (261201-bot-delete-discovery U1; US1.2; BR2.8, BR5.1, BR5.3, BR5.4): before
 * the first cycle "Ainda procurando tokens."; an empty cycle "Nenhum token passou no filtro no último ciclo." (with the
 * reason when the cycle only evaluated exits); otherwise up to 10 tokens. UNKNOWN is the written word, never 0.
 * Loading, error with "Tentar de novo" and the data are distinct states; the table scrolls inside its own region.
 *
 * 261216-web-canvas-fidelity U3 (BR3.7, BR3.12; Q4, Q13, D3-12; board WebBot): the card of the board, beside "Filtros
 * em uso" from 1280 px: the line "Ciclo das HH:MM · no máximo 10 por ciclo, nunca com dado desconhecido" (the promise
 * only in the automatic discovery, whose rule it is) and the table of at least 480 px with Token, Liquidez and Holders
 * (Mono, at the end of the cell; "desconhecido" in the neutral badge). The columns Volume 24 h, Idade and Risco left the
 * screen (Q4) and there is no column "Decisão": the system has one decision per cycle, not one per token (Q13). Each
 * value keeps its source and its time in a muted line (the mandated rule of the project: the source and the time of a
 * market data).
 */
export function LastCycleTokens({
  botId,
  timeZone,
  discovery = false,
  className,
}: {
  botId: string;
  timeZone: string;
  /** 261213-canvas-fidelity U3 (BR4.6): the bot is in the automatic discovery. */
  discovery?: boolean;
  className?: string;
}) {
  const api = useApi();
  const { expire } = useSession();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });

  const fetchCycle = useCallback(async () => {
    setLoad({ kind: 'loading' });
    try {
      setLoad({ kind: 'ready', cycle: await api.getBotLastCycle(botId) });
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setLoad({ kind: 'error' });
    }
  }, [api, botId, expire]);

  useEffect(() => {
    void fetchCycle();
  }, [fetchCycle]);

  return (
    <CanvasCard
      as="section"
      aria-labelledby="bot-last-cycle-title"
      data-testid="bot-last-cycle"
      className={cn('gap-3', className)}
    >
      <h2 id="bot-last-cycle-title" className={canvasCardTitleClasses}>
        {text.lastCycleTitle}
      </h2>
      {load.kind === 'loading' && (
        <p role="status" className="my-0 text-sm" data-testid="bot-last-cycle-loading">
          {text.lastCycleLoading}
        </p>
      )}
      {load.kind === 'error' && (
        <CanvasNotice role="alert" variant="warning" data-testid="bot-last-cycle-error">
          <p>{text.lastCycleError}</p>
          <CanvasButton
            type="button"
            variant="secondary"
            size="sm"
            className="mt-2"
            data-testid="bot-last-cycle-retry"
            onClick={() => void fetchCycle()}
          >
            {botMessages.retry}
          </CanvasButton>
        </CanvasNotice>
      )}
      {load.kind === 'ready' && (
        <Cycle cycle={load.cycle} timeZone={timeZone} discovery={discovery} />
      )}
    </CanvasCard>
  );
}

function Cycle({
  cycle,
  timeZone,
  discovery,
}: {
  cycle: LastCycleSelection;
  timeZone: string;
  discovery: boolean;
}) {
  if (!cycle.cycleAt) {
    return (
      <p className={LINE} data-testid="bot-last-cycle-searching">
        {text.searching}
      </p>
    );
  }
  const onlyExits =
    cycle.outcome && cycle.outcome !== 'SELECTED' ? text.onlyExits[cycle.outcome] : null;
  const at = botMessages.detailCanvas.cycleOf(formatClock(new Date(cycle.cycleAt), timeZone));
  return (
    <>
      {/* BR4.6: the limit of the cycle is a tested rule only of the automatic discovery, so only it says it. */}
      <p className={LINE} data-testid="bot-last-cycle-at">
        {discovery
          ? botMessages.detailCanvas.cycleLine(at, botMessages.detailCanvas.cyclePromise)
          : at}
      </p>
      {onlyExits && (
        <CanvasNotice data-testid="bot-last-cycle-only-exits">
          <p>{onlyExits}</p>
        </CanvasNotice>
      )}
      {cycle.tokens.length === 0 ? (
        <p className="my-0 text-sm" data-testid="bot-last-cycle-empty">
          {text.emptyCycle}
        </p>
      ) : (
        <TableScroll label={text.lastCycleTitle} testId="bot-last-cycle-scroll">
          <Table data-testid="bot-last-cycle-table" className="min-w-[480px]">
            <TableHeader>
              <TableRow>
                <TableHead scope="col">{text.token}</TableHead>
                {text.lastCycleColumns.map((field) => (
                  <TableHead
                    key={field}
                    scope="col"
                    className="text-right"
                    data-testid={`bot-last-cycle-head-${field}`}
                  >
                    {text.fields[field]}
                  </TableHead>
                ))}
              </TableRow>
            </TableHeader>
            <TableBody>
              {cycle.tokens.slice(0, 10).map((token) => (
                <TableRow key={`${token.chain}:${token.mint}`} data-testid="bot-last-cycle-row">
                  <th
                    scope="row"
                    title={token.mint}
                    className="px-3 py-3 text-left font-semibold [overflow-wrap:anywhere]"
                  >
                    {token.symbol ?? abbreviateMint(token.mint)}
                  </th>
                  {text.lastCycleColumns.map((name) => (
                    <FieldCell
                      key={name}
                      field={token.fields.find((candidate) => candidate.field === name)}
                      timeZone={timeZone}
                      testId={`bot-last-cycle-${token.mint}-${name}`}
                    />
                  ))}
                </TableRow>
              ))}
            </TableBody>
          </Table>
        </TableScroll>
      )}
    </>
  );
}

/** A field: the value with its source and time below, or the word "desconhecido" (never 0, never empty). */
function FieldCell({
  field,
  timeZone,
  testId,
}: {
  field: LastCycleField | undefined;
  timeZone: string;
  testId: string;
}) {
  if (!field || field.status === 'UNKNOWN' || field.value === undefined) {
    return (
      <TableCell className="py-3 text-right" data-testid={testId}>
        <Badge variant="neutral" className={unknownBadgeClasses}>
          {text.unknown}
        </Badge>
      </TableCell>
    );
  }
  const origin = [
    field.source,
    field.observedAt ? formatInstant(field.observedAt, timeZone) : undefined,
  ]
    .filter((part): part is string => Boolean(part))
    .join(' · ');
  return (
    <TableCell className="py-3 text-right" data-testid={testId}>
      <span className="font-mono text-support tabular-nums">{formatDecimal(field.value)}</span>
      {origin && <span className="block text-xs text-muted-foreground">{origin}</span>}
    </TableCell>
  );
}
