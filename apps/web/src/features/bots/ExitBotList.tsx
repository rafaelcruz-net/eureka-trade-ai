'use client';

import Link from 'next/link';
import { useCallback, useEffect, useRef, useState } from 'react';
import { ExitShell } from '@/components/shell/ExitShell';
import { SimulatedBadge } from '@/components/SimulatedBadge';
import { textLinkClasses } from '@/components/screen-classes';
import { TableScroll } from '@/components/TableScroll';
import { CanvasButton } from '@/components/ui/canvas/button';
import { CanvasCard } from '@/components/ui/canvas/card';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { useSession } from '@/features/auth/SessionProvider';
import { BotStateBadge } from '@/features/bots/BotStateBadge';
import { isUnauthenticated } from '@/features/bots/errors';
import { botExitMessages } from '@/features/bots/exit-messages';
import { isWizardState } from '@/features/bots/states';
import { RealBadge } from '@/features/real/components/RealBadge';
import { useApi } from '@/lib/api/ApiProvider';
import type { BotSummary, GuestApi } from '@/lib/api/guest-api';
import { cn } from '@/lib/utils';

const text = botExitMessages.list;

/** The largest page of the API. */
const PAGE = 100;

type Load = { kind: 'loading' } | { kind: 'error' } | { kind: 'ready'; bots: BotSummary[] };

async function everyBot(api: GuestApi): Promise<BotSummary[]> {
  const bots: BotSummary[] = [];
  let cursor: string | null = null;
  do {
    const page: Awaited<ReturnType<GuestApi['listBots']>> = await api.listBots({
      cursor,
      limit: PAGE,
    });
    bots.push(...page.items);
    cursor = page.nextCursor;
  } while (cursor !== null);
  return bots;
}

/**
 * 261229-cadastro-usuario U5, screen 11 (F6 item 1; US3.2; NFR5.3): every bot of the person with its mode and state.
 * The name opens the bot; a bot that never operated has no link, because there is nothing to stop. It reads only the
 * list: the P&L is closed for this account.
 */
export function ExitBotList() {
  const api = useApi();
  const { expire } = useSession();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const generation = useRef(0);

  const read = useCallback(async () => {
    const mine = ++generation.current;
    setLoad({ kind: 'loading' });
    try {
      const bots = await everyBot(api);
      if (mine === generation.current) {
        setLoad({ kind: 'ready', bots });
      }
    } catch (failure) {
      if (mine !== generation.current) {
        return;
      }
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setLoad({ kind: 'error' });
    }
  }, [api, expire]);

  useEffect(() => {
    void read();
    return () => {
      generation.current += 1;
    };
  }, [read]);

  return (
    <ExitShell current="bots" titleId="exit-bots-title" title={text.title} sentence={text.sentence}>
      {load.kind === 'loading' && (
        <CanvasCard>
          <p
            role="status"
            aria-busy="true"
            className="my-0 text-sm"
            data-testid="exit-bots-loading"
          >
            {text.loading}
          </p>
        </CanvasCard>
      )}
      {load.kind === 'error' && (
        <CanvasNotice role="alert" variant="warning" data-testid="exit-bots-error">
          <p>{text.error}</p>
          <CanvasButton
            type="button"
            variant="secondary"
            size="sm"
            className="mt-2"
            data-testid="exit-bots-retry"
            onClick={() => void read()}
          >
            {text.retry}
          </CanvasButton>
        </CanvasNotice>
      )}
      {load.kind === 'ready' && load.bots.length === 0 && (
        <CanvasCard data-testid="exit-bots-empty">
          <p className="my-0">{text.empty}</p>
        </CanvasCard>
      )}
      {load.kind === 'ready' && load.bots.length > 0 && (
        <CanvasCard className="gap-0 px-3 py-2 md:px-3 md:py-2">
          <TableScroll
            label={text.region}
            testId="exit-bots-scroll"
            className="rounded-none border-0"
          >
            <Table data-testid="exit-bots-list" className="min-w-[320px]">
              <TableHeader>
                <TableRow>
                  <TableHead scope="col">{text.columns.bot}</TableHead>
                  <TableHead scope="col">{text.columns.mode}</TableHead>
                  <TableHead scope="col">{text.columns.state}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {load.bots.map((bot) => (
                  <TableRow key={bot.botId} data-testid={`exit-bot-row-${bot.botId}`}>
                    <TableCell className="font-semibold [overflow-wrap:anywhere]">
                      {isWizardState(bot.state) ? (
                        bot.name
                      ) : (
                        <Link
                          href={`/bots/${bot.botId}`}
                          className={cn(textLinkClasses, 'inline-flex min-h-10 items-center')}
                          data-testid={`exit-bot-link-${bot.botId}`}
                        >
                          {bot.name}
                        </Link>
                      )}
                    </TableCell>
                    <TableCell>
                      {bot.market === 'REAL' ? (
                        <RealBadge testId={`exit-bot-mode-${bot.botId}`} />
                      ) : (
                        <SimulatedBadge testId={`exit-bot-mode-${bot.botId}`} />
                      )}
                    </TableCell>
                    <TableCell>
                      <BotStateBadge state={bot.state} testId={`exit-bot-state-${bot.botId}`} />
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </TableScroll>
        </CanvasCard>
      )}
    </ExitShell>
  );
}
