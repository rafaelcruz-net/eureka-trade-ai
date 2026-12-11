'use client';

import { useCallback, useEffect, useState } from 'react';
import { useApi } from '@/lib/api/ApiProvider';
import type { LastCycleField, LastCycleSelection } from '@/lib/api/guest-api';
import { abbreviateMint, formatDecimal, formatInstant } from '@/lib/format/format';
import { TableScroll } from '@/components/TableScroll';
import {
  mutedText,
  noticeClasses,
  subTitleClasses,
  unknownBadgeClasses,
} from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { buttonVariants } from '@/components/ui/button';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { useSession } from '@/features/auth/SessionProvider';
import { isUnauthenticated } from '@/features/bots/errors';
import { botMessages } from '@/features/bots/messages';

const text = botMessages.discovery;

type Load = { kind: 'loading' } | { kind: 'error' } | { kind: 'ready'; cycle: LastCycleSelection };

/**
 * The tokens of the last cycle of a bot (261201-bot-delete-discovery U1; US1.2; BR2.8, BR5.1, BR5.3, BR5.4): before
 * the first cycle "Ainda procurando tokens."; an empty cycle "Nenhum token passou no filtro no último ciclo." (with the
 * reason when the cycle only evaluated exits); otherwise up to 10 tokens with the five fields in the fixed order, each
 * with its source and the time of the data in the person's time zone. UNKNOWN is the written word, never 0. Loading,
 * error with "Tentar de novo" and the data are distinct states; the wide table scrolls inside its own region.
 */
export function LastCycleTokens({ botId, timeZone }: { botId: string; timeZone: string }) {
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
    // 261206-frontend-redesign U2 (W7; BR2.3): a block of the part "Filtros e último ciclo", so its title is an h3.
    // 261210-restyle-v2 U2 (W7; BR2.1): an inner card of WebBot, apart from the filters in use above it.
    <section
      aria-labelledby="bot-last-cycle-title"
      data-testid="bot-last-cycle"
      className="grid min-w-0 gap-3 rounded-md border border-border p-4"
    >
      <h3 id="bot-last-cycle-title" className={subTitleClasses}>
        {text.lastCycleTitle}
      </h3>
      {load.kind === 'loading' && (
        <p role="status" className="my-0 text-sm" data-testid="bot-last-cycle-loading">
          {text.lastCycleLoading}
        </p>
      )}
      {load.kind === 'error' && (
        <div
          role="alert"
          className={noticeClasses('destructive')}
          data-testid="bot-last-cycle-error"
        >
          <p>{text.lastCycleError}</p>
          <button
            type="button"
            className={buttonVariants({ variant: 'outline' })}
            data-testid="bot-last-cycle-retry"
            onClick={() => void fetchCycle()}
          >
            {botMessages.retry}
          </button>
        </div>
      )}
      {load.kind === 'ready' && <Cycle cycle={load.cycle} timeZone={timeZone} />}
    </section>
  );
}

function Cycle({ cycle, timeZone }: { cycle: LastCycleSelection; timeZone: string }) {
  if (!cycle.cycleAt) {
    return <p data-testid="bot-last-cycle-searching">{text.searching}</p>;
  }
  const onlyExits =
    cycle.outcome && cycle.outcome !== 'SELECTED' ? text.onlyExits[cycle.outcome] : null;
  return (
    <>
      <p className={mutedText} data-testid="bot-last-cycle-at">
        {text.cycleAt(formatInstant(cycle.cycleAt, timeZone))}
      </p>
      {onlyExits && (
        <p className={noticeClasses()} data-testid="bot-last-cycle-only-exits">
          {onlyExits}
        </p>
      )}
      {cycle.tokens.length === 0 ? (
        <p className="my-0 text-sm" data-testid="bot-last-cycle-empty">
          {text.emptyCycle}
        </p>
      ) : (
        <TableScroll label={text.tableLabel} testId="bot-last-cycle-scroll">
          <Table data-testid="bot-last-cycle-table" className="min-w-[44rem]">
            <TableHeader>
              <TableRow>
                <TableHead scope="col">{text.token}</TableHead>
                {text.fieldOrder.map((field) => (
                  <TableHead key={field} scope="col" data-testid={`bot-last-cycle-head-${field}`}>
                    {text.fields[field]} ({text.units[field]})
                  </TableHead>
                ))}
              </TableRow>
            </TableHeader>
            <TableBody>
              {cycle.tokens.slice(0, 10).map((token) => (
                <TableRow key={`${token.chain}:${token.mint}`} data-testid="bot-last-cycle-row">
                  <th scope="row" title={token.mint} className="px-3 py-2 text-left font-medium">
                    {token.symbol ? `${token.symbol} · ` : ''}
                    {abbreviateMint(token.mint)}
                  </th>
                  {text.fieldOrder.map((name) => (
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

/** One of the five fields: the value with its source and time, or the word "unknown" (never 0, never empty). */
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
      // 261210-restyle-v2 U2 (BR4.1): the unknown in the neutral badge with the text of today ("? unknown"); the test id
      // stays on the cell and no data-status is created.
      <TableCell data-testid={testId}>
        <Badge variant="neutral" className={unknownBadgeClasses}>
          ? {text.unknown}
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
    <TableCell data-testid={testId}>
      <span className="font-mono tabular-nums">{formatDecimal(field.value)}</span>
      {origin && <span className="text-xs text-muted-foreground"> ({origin})</span>}
    </TableCell>
  );
}
