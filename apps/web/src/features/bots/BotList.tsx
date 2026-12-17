'use client';

import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { useCallback, useEffect, useRef, useState } from 'react';
import { Info } from 'lucide-react';
import { RequestCancelled } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type {
  BotPage,
  BotState,
  BotSummary,
  LamportsAmount,
  PnlAmount,
  PnlByMode,
} from '@/lib/api/guest-api';
import { TableScroll } from '@/components/TableScroll';
import { signColorClasses, unknownBadgeClasses } from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { CanvasButton, canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasCard } from '@/components/ui/canvas/card';
import { canvasInputClasses, canvasLabelClasses } from '@/components/ui/canvas/field';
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
import { parseSelectionKind } from '@/features/bots/selection-kind';
import { forgetDeleted, takePendingUndo, type PendingUndo } from '@/features/bots/deletion-state';
import { UndoToast } from '@/features/bots/UndoToast';
import { SimulatedBadge } from '@/components/SimulatedBadge';
import { RealBadge } from '@/features/real/components/RealBadge';
import {
  BotModeFilter,
  parseModeFilter,
  type BotModeFilterValue,
} from '@/features/bots/BotModeFilter';
import { botListModeMessages as listText } from '@/features/bots/mode-messages';
import { formatSol, formatUsd, solSign, usdSign } from '@/features/pnl/money-format';
import { modeMessages } from '@/features/pnl/mode-messages';
import { useSession } from '@/features/auth/SessionProvider';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { BotsShell } from '@/features/bots/BotsShell';
import { BotStateBadge } from '@/features/bots/BotStateBadge';
import { isUnauthenticated } from '@/features/bots/errors';
import { botMessages } from '@/features/bots/messages';
import { isWizardState, reasonsText, resumesAtText, stateText } from '@/features/bots/states';

const text = botMessages;
const STATES: BotState[] = ['DRAFT', 'VALIDATED', 'ACTIVE', 'PAUSED', 'CLOSING_PENDING', 'STOPPED'];

type Load = { kind: 'loading' } | { kind: 'error' } | { kind: 'ready'; page: BotPage };
/** The P&L by mode of the lines: `null` while loading or after a failure of the route (each line says so). */
type PnlLoad = { kind: 'loading' } | { kind: 'failed' } | { kind: 'ready'; byMode: PnlByMode };

function browserTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone;
}

/** The address of the list for a filter (BR1.2): ALL takes `mode` out of it. */
function addressOf(mode: BotModeFilterValue): string {
  return mode === 'ALL' ? '/bots' : `/bots?mode=${mode}`;
}

/**
 * The bot list (US4.4, BR6.1, BR6.4): every bot of the person with its state and pause reasons in text, "volta a
 * operar às HH:MM" in the person's time zone, "N de 3 bots ativos", drafts with "Retomar"; loading, error and empty are
 * distinct states.
 *
 * 261121-paper-real-unico U3 (BR1.1 to BR1.7; AC2.3.1 to AC2.3.5): the filter by mode lives in `?mode=` (an invalid
 * value is "Todos" and leaves the address without a request of its own); a change replaces the address and reads
 * listBots and C4 with the same `market` (none in "Todos"), each in its own slot with its AbortController, so only the
 * answer of the last request reaches the screen. The screen never sorts nor counts.
 *
 * 261216-web-canvas-fidelity U3 (F5; BR3.10, BR3.20; Q1, D3-1; board WebBots): rebuilt from its board. The h1 is
 * "Bots" (the list keeps both modes: it is the only way to the REAL bots), the filter by state (native select), the
 * filter by mode under the segmented look, the counter and "Criar bot"; the card "Lista de bots" with the region "Tabela
 * de bots" and the columns Nome, Modo, Estado (badge and note), Seleção, P&L and Ações, where a line has only "Abrir"
 * (or "Retomar" on a draft). Pausar, the quick Retomar and Excluir left the line: they live on the screen of the bot
 * (Q1); a deletion made there shows its "Desfazer" here, in the notice of the canvas, as the other notices.
 */
export function BotList({ timeZone }: { timeZone?: string } = {}) {
  const zone = timeZone ?? browserTimeZone();
  const status = useRequireSession('/bots');
  const api = useApi();
  const router = useRouter();
  const search = useSearchParams();
  const { expire } = useSession();
  const requested = search?.get('mode') ?? null;
  const [mode, setMode] = useState<BotModeFilterValue>(() => parseModeFilter(requested));
  const [filter, setFilter] = useState<BotState | ''>('');
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const [pnl, setPnl] = useState<PnlLoad>({ kind: 'loading' });
  const [totalCount, setTotalCount] = useState<number | null>(null);
  const [focusAll, setFocusAll] = useState(0);
  const slots = useRef<{ list?: AbortController; byMode?: AbortController }>({});
  // 261201-bot-delete-discovery U2 (M7; BR7.2): the notice "Desfazer" of a deletion made on the screen of the bot.
  const [undo, setUndo] = useState<(PendingUndo & { serial: number; key: string }) | null>(null);

  // BR7.2: a deletion made on the screen of the bot shows its notice here, once.
  useEffect(() => {
    const pending = takePendingUndo();
    if (pending) {
      setUndo({ ...pending, serial: 1, key: crypto.randomUUID() });
    }
  }, []);

  // BR1.7: an invalid `?mode` is "Todos" and leaves the address.
  useEffect(() => {
    if (requested !== null && parseModeFilter(requested) !== requested) {
      router.replace('/bots');
    }
    // Only the first address is checked; later changes are the screen's own.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(
    () => () => {
      slots.current.list?.abort();
      slots.current.byMode?.abort();
    },
    [],
  );

  const fetchPnl = useCallback(async () => {
    slots.current.byMode?.abort();
    const controller = new AbortController();
    slots.current.byMode = controller;
    setPnl({ kind: 'loading' });
    try {
      const byMode = await api.getPnlByMode(
        { market: mode === 'ALL' ? undefined : mode },
        { signal: controller.signal },
      );
      if (slots.current.byMode === controller) {
        setPnl({ kind: 'ready', byMode });
      }
    } catch (failure) {
      if (failure instanceof RequestCancelled || slots.current.byMode !== controller) {
        return;
      }
      if (!isUnauthenticated(failure)) {
        // F5, BR4.3: a failed P&L never blocks the list; each line says "P&L indisponível agora".
        setPnl({ kind: 'failed' });
      }
    }
  }, [api, mode]);

  const fetchList = useCallback(async () => {
    slots.current.list?.abort();
    const controller = new AbortController();
    slots.current.list = controller;
    setLoad({ kind: 'loading' });
    try {
      const page = await api.listBots(
        { state: filter || undefined, market: mode === 'ALL' ? undefined : mode },
        { signal: controller.signal },
      );
      if (slots.current.list === controller) {
        setLoad({ kind: 'ready', page });
        if (page.totalCount !== undefined) {
          setTotalCount(page.totalCount);
        }
      }
    } catch (failure) {
      if (failure instanceof RequestCancelled || slots.current.list !== controller) {
        return;
      }
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setLoad({ kind: 'error' });
    }
  }, [api, expire, filter, mode]);

  const fetchBots = useCallback(async () => {
    // 261121-paper-real-unico U1 (F5, BR4.3): the list and the P&L by mode in parallel.
    await Promise.all([fetchList(), fetchPnl()]);
  }, [fetchList, fetchPnl]);

  useEffect(() => {
    if (status === 'authenticated') {
      void fetchBots();
    }
  }, [status, fetchBots]);

  function changeMode(next: BotModeFilterValue) {
    if (next === mode) {
      return;
    }
    setMode(next);
    router.replace(addressOf(next));
  }

  function showAll() {
    changeMode('ALL');
    setFocusAll((value) => value + 1);
  }

  async function undoDeletion(pending: PendingUndo & { key: string }) {
    await api.undoBotDeletion(pending.botId, pending.key);
    forgetDeleted(pending.botId);
    await fetchBots();
  }

  const dismissUndo = useCallback(() => setUndo(null), []);

  const byMode = pnl.kind === 'ready' ? pnl.byMode : null;
  const simulatedVisible =
    mode !== 'REAL' &&
    load.kind === 'ready' &&
    load.page.items.some((bot) => bot.market === 'PAPER');
  const page = load.kind === 'ready' ? load.page : null;
  // 261121-paper-real-unico U4 (BR6.1 to BR6.3, D5): the notice of the own quantity follows the flag the api reports
  // (C7) and the filter only, never the current page; absent (an api before the U4) or false, the list is today's.
  const ownQuantityVisible = page?.realOwnQuantitySell === true && mode !== 'PAPER';
  const hasBots = totalCount !== null && totalCount > 0;
  return (
    // D3-1: the list holds the bots of both modes, so its h1 "Bots" carries no badge of one mode.
    <BotsShell title={listText.title} testId="bots" tag={null}>
      {/* The bar of WebBots: the filters, the counter and "Criar bot" at the end; it wraps below 1280 px. */}
      <div className="flex flex-wrap items-end gap-4" data-testid="bots-controls">
        <div className="flex min-w-0 flex-[0_1_260px] flex-col gap-1.5">
          <label htmlFor="bots-filter" className={canvasLabelClasses}>
            {text.stateFilter}
          </label>
          <select
            id="bots-filter"
            value={filter}
            data-testid="bots-filter"
            className={cn(canvasInputClasses, 'px-3')}
            onChange={(event) => setFilter(event.target.value as BotState | '')}
          >
            <option value="">{text.allStates}</option>
            {STATES.map((state) => (
              <option key={state} value={state}>
                {stateText(state)}
              </option>
            ))}
          </select>
        </div>
        {hasBots && (
          <BotModeFilter
            key={`filter-${focusAll}`}
            value={mode}
            onChange={changeMode}
            matchingCount={page?.matchingCount}
            totalCount={page?.totalCount}
            autoFocus
          />
        )}
        {page && (
          <p
            className="my-0 pb-2.5 text-sm text-muted-foreground tabular-nums"
            data-testid="bots-counter"
          >
            {text.activeCounter(page.activeCount, page.activeLimit)}
          </p>
        )}
        <p className="my-0 ml-auto">
          <Link
            href="/bots/new"
            data-testid="bots-create"
            className={canvasButtonVariants({ variant: 'primary' })}
          >
            {text.create}
          </Link>
        </p>
      </div>
      {undo && (
        <UndoToast
          key={undo.serial}
          name={undo.name}
          onUndo={() => undoDeletion(undo)}
          onDismiss={dismissUndo}
        />
      )}
      {load.kind === 'loading' && (
        <CanvasCard>
          <p role="status" aria-busy="true" className="my-0 text-sm" data-testid="bots-loading">
            {text.loading}
          </p>
        </CanvasCard>
      )}
      {load.kind === 'error' && (
        <CanvasNotice role="alert" variant="warning" data-testid="bots-error">
          <p>{text.error}</p>
          <CanvasButton
            type="button"
            variant="secondary"
            size="sm"
            className="mt-2"
            data-testid="bots-retry"
            onClick={() => void fetchList()}
          >
            {text.retry}
          </CanvasButton>
        </CanvasNotice>
      )}
      {page && (
        <>
          {simulatedVisible && (
            <CanvasNotice role="note" icon={Info} data-testid="bots-disclaimer">
              <p>{listText.disclaimer}</p>
            </CanvasNotice>
          )}
          {ownQuantityVisible && (
            <CanvasNotice
              role="status"
              aria-label={listText.ownQuantityNotice}
              data-testid="bots-own-quantity-notice"
            >
              <p>{listText.ownQuantityNotice}</p>
            </CanvasNotice>
          )}
          {pnl.kind === 'failed' && page.items.length > 0 && (
            <CanvasNotice variant="warning" data-testid="bots-pnl-failed">
              <p className="flex flex-wrap items-center gap-2">
                {listText.pnlUnavailable}{' '}
                <CanvasButton
                  type="button"
                  variant="secondary"
                  size="sm"
                  data-testid="bots-pnl-retry"
                  onClick={() => void fetchPnl()}
                >
                  {text.retry}
                </CanvasButton>
              </p>
            </CanvasNotice>
          )}
          {page.items.length === 0 ? (
            <EmptyList
              mode={mode}
              filtered={filter !== ''}
              totalCount={page.totalCount}
              onShowAll={showAll}
            />
          ) : (
            // The section "Lista de bots" of the board (8 px 12 px), the region "Tabela de bots" and the table of at
            // least 720 px.
            <CanvasCard
              as="section"
              aria-label={text.listTable.card}
              className="gap-0 px-3 py-2 md:px-3 md:py-2"
              data-testid="bots-list-card"
            >
              <TableScroll
                label={text.listTable.region}
                testId="bots-list-scroll"
                className="rounded-none border-0"
              >
                <Table data-testid="bots-list" className="min-w-[720px]">
                  <TableHeader>
                    <TableRow>
                      <TableHead scope="col">{text.listTable.name}</TableHead>
                      <TableHead scope="col">{listText.modeColumn}</TableHead>
                      <TableHead scope="col">{text.listTable.state}</TableHead>
                      <TableHead scope="col">{text.listTable.selection}</TableHead>
                      <TableHead scope="col" className="text-right">
                        {listText.pnlColumn}
                      </TableHead>
                      <TableHead scope="col" className="text-right">
                        {text.listTable.actions}
                      </TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {page.items.map((bot) => (
                      <BotRow key={bot.botId} bot={bot} zone={zone} pnl={pnlOf(bot, byMode)} />
                    ))}
                  </TableBody>
                </Table>
              </TableScroll>
            </CanvasCard>
          )}
        </>
      )}
    </BotsShell>
  );
}

/**
 * BR1.3 (AC2.3.4): the person without any bot and the list empty by a filter have different texts; "Ver todos os
 * bots" brings the filter back to "Todos" (the focus goes to its radio). BR3.20: in the card of the board.
 */
function EmptyList({
  mode,
  filtered,
  totalCount,
  onShowAll,
}: {
  mode: BotModeFilterValue;
  filtered: boolean;
  totalCount?: number;
  onShowAll: () => void;
}) {
  const none = totalCount === 0 || (totalCount === undefined && mode === 'ALL' && !filtered);
  if (none) {
    return (
      <CanvasCard data-testid="bots-empty">
        <p className="my-0">{text.empty}</p>
        <div>
          <Link
            href="/bots/new"
            data-testid="bots-create-first"
            className={canvasButtonVariants({ variant: 'primary' })}
          >
            {text.createFirst}
          </Link>
        </div>
      </CanvasCard>
    );
  }
  if (mode === 'ALL') {
    return (
      <CanvasCard data-testid="bots-empty-state">
        <p className="my-0">{listText.emptyState}</p>
      </CanvasCard>
    );
  }
  return (
    <CanvasCard data-testid="bots-empty-mode">
      <p className="my-0">{mode === 'REAL' ? listText.emptyReal : listText.emptyPaper}</p>
      <div>
        <CanvasButton
          type="button"
          variant="secondary"
          data-testid="bots-show-all"
          onClick={onShowAll}
        >
          {listText.showAll}
        </CanvasButton>
      </div>
    </CanvasCard>
  );
}

/** The P&L of one line, as the list shows it: a draft has none, a failed block or route is unavailable. */
type LinePnl =
  | { kind: 'draft' }
  | { kind: 'unavailable' }
  | { kind: 'usd'; amount: PnlAmount }
  | { kind: 'sol'; amount: LamportsAmount };

/**
 * 261121-paper-real-unico U1 (BR4.3): the line of the bot in the block of ITS mode of C4, found by its id, without any
 * arithmetic. A PAPER bot shows US$, a REAL bot SOL, never the other way round.
 */
function pnlOf(bot: BotSummary, byMode: PnlByMode | null): LinePnl {
  if (isWizardState(bot.state)) {
    return { kind: 'draft' };
  }
  if (bot.market === 'REAL') {
    const real = byMode?.real;
    if (real === undefined || real.status !== 'AVAILABLE') {
      return { kind: 'unavailable' };
    }
    const line = real.bots.find((entry) => entry.botId === bot.botId);
    return line ? { kind: 'sol', amount: line.totalLamports } : { kind: 'unavailable' };
  }
  const paper = byMode?.paper;
  if (paper === undefined || paper.status !== 'AVAILABLE') {
    return { kind: 'unavailable' };
  }
  const line = paper.bots.find((entry) => entry.botId === bot.botId);
  return line ? { kind: 'usd', amount: line.total } : { kind: 'unavailable' };
}

/** The P&L of the line in Mono 13 px at the end of its cell, with the sign in the text (never the color alone). */
function LinePnlView({ pnl, botId }: { pnl: LinePnl; botId: string }) {
  const testId = `bots-pnl-${botId}`;
  if (pnl.kind === 'draft') {
    return (
      <span className="font-mono text-support text-text-secondary" data-testid={testId}>
        {listText.draftPnl}
      </span>
    );
  }
  if (pnl.kind === 'unavailable') {
    return (
      <span className="text-support text-muted-foreground" data-testid={testId}>
        {listText.pnlUnavailable}
      </span>
    );
  }
  if (pnl.amount.status === 'UNKNOWN') {
    return (
      <Badge
        variant="neutral"
        data-testid={testId}
        data-status="UNKNOWN"
        className={unknownBadgeClasses}
      >
        {modeMessages.unknown(modeMessages.unknownReasons[pnl.amount.reason] ?? pnl.amount.reason)}
      </Badge>
    );
  }
  const value = pnl.amount.value;
  const sign = pnl.kind === 'usd' ? usdSign(value) : solSign(value);
  return (
    <span
      className={cn(
        'font-mono text-support tabular-nums',
        sign === 'zero' ? 'text-text-secondary' : signColorClasses(sign),
      )}
      data-testid={testId}
      data-sign={sign}
    >
      {pnl.kind === 'usd' ? formatUsd(value) : formatSol(value)}
    </span>
  );
}

/**
 * 261213-canvas-fidelity U3 (BR1.4, BR1.8): the kind of the selection of the bot, read from the optional `selectionKind`
 * of the list item (no other read per bot); absent or out of the closed list, "desconhecido" in the neutral badge.
 */
function SelectionCell({ bot }: { bot: BotSummary }) {
  const kind = parseSelectionKind(bot.selectionKind);
  const testId = `bots-selection-${bot.botId}`;
  if (kind === null) {
    return (
      <Badge variant="neutral" data-testid={testId} data-status="UNKNOWN">
        {botMessages.discovery.unknown}
      </Badge>
    );
  }
  return (
    <span className="text-text-secondary" data-testid={testId} data-kind={kind}>
      {botMessages.discovery.kinds[kind]}
    </span>
  );
}

function BotRow({ bot, zone, pnl }: { bot: BotSummary; zone: string; pnl: LinePnl }) {
  const restart = resumesAtText(bot.resumesAt, zone);
  const draft = bot.state === 'DRAFT';
  const notes = [
    ...(bot.pauseReasons.length > 0 ? [reasonsText(bot.pauseReasons).join('; ')] : []),
  ];
  return (
    <TableRow data-testid={`bots-row-${bot.botId}`}>
      <TableCell className="py-4 font-semibold [overflow-wrap:anywhere]">{bot.name}</TableCell>
      <TableCell className="py-4">
        <span data-testid={`bots-mode-${bot.botId}`}>
          {bot.market === 'REAL' ? (
            <RealBadge testId={`bots-mode-badge-${bot.botId}`} />
          ) : (
            <SimulatedBadge testId={`bots-mode-badge-${bot.botId}`} />
          )}
        </span>
      </TableCell>
      <TableCell className="py-4 [overflow-wrap:anywhere]">
        {/* The state in its badge with the note below it (12 px, muted): the reasons and the restart. */}
        <BotStateBadge state={bot.state} testId={`bots-state-${bot.botId}`} />
        {notes.length > 0 && (
          <span
            data-testid={`bots-reasons-${bot.botId}`}
            className="mt-0.5 block text-xs text-muted-foreground"
          >
            {notes.join('; ')}
          </span>
        )}
        {restart && (
          <span
            data-testid={`bots-restart-${bot.botId}`}
            className="mt-0.5 block text-xs text-muted-foreground"
          >
            {restart}
          </span>
        )}
      </TableCell>
      <TableCell className="py-4">
        <SelectionCell bot={bot} />
      </TableCell>
      <TableCell className="py-4 text-right">
        <LinePnlView pnl={pnl} botId={bot.botId} />
      </TableCell>
      <TableCell className="py-4 text-right">
        {/* "Retomar" takes a draft to the wizard; any other bot is "Abrir" to its screen (Q1). */}
        <Link
          href={draft ? `/bots/new/${bot.botId}` : `/bots/${bot.botId}`}
          data-testid={`bots-open-${bot.botId}`}
          className={canvasButtonVariants({ variant: 'secondary', size: 'sm' })}
        >
          {draft ? text.resumeDraft : text.open}
        </Link>
      </TableCell>
    </TableRow>
  );
}
