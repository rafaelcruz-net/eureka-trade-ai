'use client';

import { useParams } from 'next/navigation';
import { useCallback, useEffect, useRef, useState } from 'react';
import { mutedText } from '@/components/screen-classes';
import { ExitShell } from '@/components/shell/ExitShell';
import { SimulatedBadge } from '@/components/SimulatedBadge';
import { TableScroll } from '@/components/TableScroll';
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
import { useSession } from '@/features/auth/SessionProvider';
import { BotNotFound } from '@/features/bots/BotNotFound';
import { BotStateBadge } from '@/features/bots/BotStateBadge';
import { commandErrorText, isUnauthenticated } from '@/features/bots/errors';
import { botExitMessages } from '@/features/bots/exit-messages';
import { RealCloseDialog } from '@/features/bots/RealCloseDialog';
import { StopConfirmDialog } from '@/features/bots/StopConfirmDialog';
import { validCommands } from '@/features/bots/states';
import { RealBadge } from '@/features/real/components/RealBadge';
import { useTracking } from '@/features/real/hooks/useTracking';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { BotDetail, BotPosition, BotState } from '@/lib/api/guest-api';
import { abbreviateMint, formatDecimal } from '@/lib/format/format';

const text = botExitMessages.detail;

type Load =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'not-found' }
  | { kind: 'ready'; bot: BotDetail };

type Part<T> = { kind: 'loading' } | { kind: 'error' } | { kind: 'ready'; value: T };

const isClosing = (bot: BotDetail) => bot.state === 'CLOSING_PENDING';

/**
 * 261229-cadastro-usuario U5, screen 19 (F6 items 2 to 6; PD-4; US3.2; NFR5.3, NFR5.6, NFR7.5): one bot of who can only
 * leave: its state, its positions and, in the simulated mode, how many orders it has.
 *
 * - "Encerrar" with the bot active or paused, with the confirmation of today, even when the positions cannot be read;
 * - while the bot is closing it is read again every 3 s for 2 minutes at most; then "Atualizar" looks again;
 * - a stopped REAL bot sells what is left with the dialog of today, which here never speaks of deleting the bot;
 * - a part that could not be read says so; it is never "no positions" (R5).
 */
export function ExitBotDetail() {
  const { botId } = useParams<{ botId: string }>();
  const api = useApi();
  const { expire } = useSession();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const [positions, setPositions] = useState<Part<BotPosition[]>>({ kind: 'loading' });
  const [orders, setOrders] = useState<Part<number>>({ kind: 'loading' });
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [dialog, setDialog] = useState<'stop' | 'close' | null>(null);
  const stopButton = useRef<HTMLButtonElement>(null);
  const closeButton = useRef<HTMLButtonElement>(null);
  const generation = useRef(0);

  /** Runs a read; its result counts only while no newer reading of the screen started. */
  const readPart = useCallback(
    async <T,>(read: () => Promise<T>, show: (part: Part<T>) => void, mine: number) => {
      show({ kind: 'loading' });
      try {
        const value = await read();
        if (mine === generation.current) {
          show({ kind: 'ready', value });
        }
      } catch (failure) {
        if (mine !== generation.current) {
          return;
        }
        if (isUnauthenticated(failure)) {
          expire();
          return;
        }
        show({ kind: 'error' });
      }
    },
    [expire],
  );

  const readPositions = useCallback(
    (mine = generation.current) =>
      readPart(async () => (await api.listBotPositions(botId)).items, setPositions, mine),
    [api, botId, readPart],
  );

  const {
    tracking,
    start: follow,
    stop: unfollow,
  } = useTracking(
    () =>
      api.getBot(botId).catch((failure: unknown) => {
        if (isUnauthenticated(failure)) {
          expire();
        }
        throw failure;
      }),
    (bot) => !isClosing(bot),
  );

  const readAll = useCallback(async () => {
    const mine = ++generation.current;
    unfollow();
    try {
      const bot = await api.getBot(botId);
      if (mine !== generation.current) {
        return;
      }
      setLoad({ kind: 'ready', bot });
      void readPositions(mine);
      if (bot.market === 'PAPER') {
        void readPart(
          async () => (await api.listBotTrades(botId, { limit: 1 })).total,
          setOrders,
          mine,
        );
      }
      if (isClosing(bot)) {
        follow();
      }
    } catch (failure) {
      if (mine !== generation.current) {
        return;
      }
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setLoad(
        failure instanceof ApiError && failure.status === 404
          ? { kind: 'not-found' }
          : { kind: 'error' },
      );
    }
  }, [api, botId, expire, follow, unfollow, readPart, readPositions]);

  useEffect(() => {
    void readAll();
    return () => {
      generation.current += 1;
    };
  }, [readAll]);

  // The end of the closing: the state it reached, and the positions as they are now.
  const finished = tracking.kind === 'done' ? tracking.latest : null;
  useEffect(() => {
    if (finished) {
      setLoad({ kind: 'ready', bot: finished });
      void readPositions();
    }
  }, [finished, readPositions]);

  async function stop() {
    setDialog(null);
    setBusy(true);
    setNotice(null);
    try {
      await api.runBotCommand(botId, 'stop');
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setNotice(commandErrorText(failure));
    }
    await readAll();
    setBusy(false);
  }

  return (
    <ExitShell current="bots" titleId="exit-bot-title" title={text.title} sentence={text.sentence}>
      {body()}
    </ExitShell>
  );

  function body() {
    if (load.kind === 'loading') {
      return (
        <CanvasCard>
          <p role="status" aria-busy="true" className="my-0 text-sm" data-testid="exit-bot-loading">
            {text.loading}
          </p>
        </CanvasCard>
      );
    }
    if (load.kind === 'not-found') {
      return <BotNotFound />;
    }
    if (load.kind === 'error') {
      return (
        <Retry testId="exit-bot-error" onRetry={() => void readAll()}>
          {text.error}
        </Retry>
      );
    }
    const { bot } = load;
    const real = bot.market === 'REAL';
    const stoppable = validCommands(bot.state as BotState).includes('stop');
    const stopped = bot.state === 'STOPPED';
    const open = positions.kind === 'ready' ? positions.value : null;
    const sellable =
      real &&
      stopped &&
      (positions.kind === 'error' ||
        (open !== null && open.length > 0) ||
        !!bot.openCloseRequestId);
    const hint = real ? realHint(stoppable, stopped, sellable) : paperHint(orders);
    return (
      <CanvasCard as="section" aria-labelledby="exit-bot-name" data-testid="exit-bot">
        <div className="flex flex-wrap items-center gap-3">
          <h2 id="exit-bot-name" className={canvasCardTitleClasses}>
            {bot.name}
          </h2>
          {real ? <RealBadge testId="exit-bot-mode" /> : <SimulatedBadge testId="exit-bot-mode" />}
          <BotStateBadge state={bot.state as BotState} testId="exit-bot-state" />
          {stoppable && (
            <CanvasButton
              ref={stopButton}
              type="button"
              variant="secondary"
              size="sm"
              className="ml-auto"
              disabled={busy}
              data-testid="exit-bot-stop"
              onClick={() => setDialog('stop')}
            >
              {busy ? text.stopping : text.stop}
            </CanvasButton>
          )}
          {sellable && (
            <CanvasButton
              ref={closeButton}
              type="button"
              variant="secondary"
              size="sm"
              className="ml-auto"
              data-testid="exit-bot-close-positions"
              onClick={() => setDialog('close')}
            >
              {text.closePositions}
            </CanvasButton>
          )}
        </div>
        {notice && (
          <CanvasNotice role="alert" variant="warning" data-testid="exit-bot-notice">
            <p>{notice}</p>
          </CanvasNotice>
        )}
        {isClosing(bot) && tracking.kind === 'timeout' && (
          <CanvasNotice role="status" variant="warning" data-testid="exit-bot-still-stopping">
            <p>{text.stillStopping}</p>
            <CanvasButton
              type="button"
              variant="secondary"
              size="sm"
              className="mt-2"
              data-testid="exit-bot-refresh"
              onClick={() => void readAll()}
            >
              {text.refresh}
            </CanvasButton>
          </CanvasNotice>
        )}
        {isClosing(bot) && tracking.kind === 'tracking' && (
          <p role="status" className={mutedText} data-testid="exit-bot-following">
            {text.following}
          </p>
        )}
        {hint !== null && (
          <p className={mutedText} data-testid="exit-bot-hint">
            {hint}
          </p>
        )}
        <Positions name={bot.name} positions={positions} onRetry={() => void readPositions()} />
        {dialog === 'stop' && (
          <StopConfirmDialog
            positions={open}
            loading={positions.kind === 'loading'}
            returnFocusTo={stopButton.current}
            onCancel={() => setDialog(null)}
            onConfirm={() => void stop()}
          />
        )}
        {dialog === 'close' && (
          <RealCloseDialog
            botId={bot.botId}
            openRequestId={bot.openCloseRequestId ?? null}
            returnFocusTo={closeButton.current}
            onClose={() => {
              setDialog(null);
              void readAll();
            }}
          />
        )}
      </CanvasCard>
    );
  }
}

function realHint(stoppable: boolean, stopped: boolean, sellable: boolean): string | null {
  if (stoppable) {
    return text.stopFirst;
  }
  if (!stopped) {
    return null;
  }
  return sellable ? text.closeNow : text.stopped;
}

function paperHint(orders: Part<number>): string {
  const count =
    orders.kind === 'ready'
      ? `${text.orders(orders.value)} `
      : orders.kind === 'error'
        ? `${text.ordersUnread} `
        : '';
  return `${count}${text.paperSale}`;
}

function Positions({
  name,
  positions,
  onRetry,
}: {
  name: string;
  positions: Part<BotPosition[]>;
  onRetry: () => void;
}) {
  if (positions.kind === 'loading') {
    return (
      <p role="status" className="my-0 text-sm" data-testid="exit-bot-positions-loading">
        {text.positionsLoading}
      </p>
    );
  }
  if (positions.kind === 'error') {
    return (
      <Retry testId="exit-bot-positions-error" onRetry={onRetry}>
        {text.positionsError}
      </Retry>
    );
  }
  if (positions.value.length === 0) {
    return (
      <p className="my-0" data-testid="exit-bot-no-positions">
        {text.noPositions}
      </p>
    );
  }
  return (
    <TableScroll label={text.positions(name)} testId="exit-bot-positions">
      <Table className="min-w-[240px]">
        <TableHeader>
          <TableRow>
            <TableHead scope="col">{text.columns.token}</TableHead>
            <TableHead scope="col">{text.columns.quantity}</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {positions.value.map((position) => (
            <TableRow key={position.mint} data-testid="exit-bot-position">
              <TableCell className="[overflow-wrap:anywhere]">
                {position.symbol ?? abbreviateMint(position.mint)}
              </TableCell>
              <TableCell className="font-mono tabular-nums">
                {formatDecimal(position.quantity)}
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </TableScroll>
  );
}

function Retry({
  testId,
  onRetry,
  children,
}: {
  testId: string;
  onRetry: () => void;
  children: string;
}) {
  return (
    <CanvasNotice role="alert" variant="warning" data-testid={testId}>
      <p>{children}</p>
      <CanvasButton
        type="button"
        variant="secondary"
        size="sm"
        className="mt-2"
        data-testid={`${testId}-retry`}
        onClick={onRetry}
      >
        {text.retry}
      </CanvasButton>
    </CanvasNotice>
  );
}
