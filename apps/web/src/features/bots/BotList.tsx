'use client';

import Link from 'next/link';
import { useRouter, useSearchParams } from 'next/navigation';
import { useCallback, useEffect, useRef, useState } from 'react';
import { RequestCancelled } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type {
  BotCommand,
  BotPage,
  BotState,
  BotSummary,
  DeletionResult,
  LamportsAmount,
  PnlAmount,
  PnlByMode,
} from '@/lib/api/guest-api';
import { Inbox, Trash2 } from 'lucide-react';
import { TableScroll } from '@/components/TableScroll';
import {
  actionsClasses,
  fieldClasses,
  noticeClasses,
  signColorClasses,
  unknownBadgeClasses,
} from '@/components/screen-classes';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { Badge } from '@/components/ui/badge';
import { Button, buttonVariants } from '@/components/ui/button';
import { CardSection } from '@/components/ui/card';
import { parseSelectionKind } from '@/features/bots/selection-kind';
import { Label } from '@/components/ui/label';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { Skeleton } from '@/components/ui/skeleton';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { cn } from '@/lib/utils';
import { DeleteBotDialog } from '@/features/bots/DeleteBotDialog';
import { deletionMessages } from '@/features/bots/deletion-messages';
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
import { modeMessages } from '@/features/pnl/mode-messages';
import { formatSol, formatUsd, solSign, usdSign } from '@/features/pnl/money-format';
import { useSession } from '@/features/auth/SessionProvider';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { BotsShell } from '@/features/bots/BotsShell';
import { BotStateBadge } from '@/features/bots/BotStateBadge';
import { commandErrorText, isUnauthenticated } from '@/features/bots/errors';
import { botMessages } from '@/features/bots/messages';
import {
  isWizardState,
  reasonsText,
  resumesAtText,
  stateText,
  validCommands,
} from '@/features/bots/states';

const text = botMessages;
const STATES: BotState[] = ['DRAFT', 'VALIDATED', 'ACTIVE', 'PAUSED', 'CLOSING_PENDING', 'STOPPED'];
const QUICK: BotCommand[] = ['pause', 'resume'];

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
 * operar às HH:MM" in the person's time zone, the valid actions only, "N de 3 bots ativos", drafts with "Retomar";
 * loading, error and empty are distinct states.
 *
 * 261121-paper-real-unico U3 (BR1.1 to BR1.7; AC2.3.1 to AC2.3.5): the filter by mode lives in `?mode=` (an invalid
 * value is "Todos" and leaves the address without a request of its own); a change replaces the address and reads
 * listBots and C4 with the same `market` (none in "Todos"), each in its own slot with its AbortController, so only the
 * answer of the last request reaches the screen. The screen never sorts nor counts: the order and "Mostrando N de M
 * bots." come from the API. The disclaimer of the simulated mode never shows with the filter Real.
 *
 * 261121-paper-real-unico U4 (FR6.2): with `realOwnQuantitySell` true and the filter "Todos" or "Real", a status notice
 * says, in plain text, that each real bot sells only what it bought itself.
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
  const [notice, setNotice] = useState<string | null>(null);
  const [pnl, setPnl] = useState<PnlLoad>({ kind: 'loading' });
  const [totalCount, setTotalCount] = useState<number | null>(null);
  const [focusAll, setFocusAll] = useState(0);
  const slots = useRef<{ list?: AbortController; byMode?: AbortController }>({});
  // 261201-bot-delete-discovery U2 (M5, M7; BR7.1, BR7.2): the dialog of the deletion, the notice "Desfazer" of the
  // LAST deletion (a new one replaces it through its key) and the sentence of a deletion without undo.
  const [deleting, setDeleting] = useState<{ bot: BotSummary; opener: HTMLElement | null } | null>(
    null,
  );
  const [undo, setUndo] = useState<(PendingUndo & { serial: number; key: string }) | null>(null);
  const [deletedNotice, setDeletedNotice] = useState<string | null>(null);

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

  async function run(bot: BotSummary, command: BotCommand) {
    setNotice(null);
    try {
      await api.runBotCommand(bot.botId, command);
    } catch (failure) {
      setNotice(commandErrorText(failure));
    }
    await fetchBots();
  }

  /** BR7.2: MARKED shows the notice "Desfazer" (replacing any other); HARD_DELETED has none. */
  function deleted(bot: BotSummary, result: DeletionResult, message?: string) {
    setDeleting(null);
    setNotice(null);
    setDeletedNotice(message ?? null);
    if (result.outcome === 'MARKED' && !message) {
      setUndo((previous) => ({
        botId: bot.botId,
        name: bot.name,
        serial: (previous?.serial ?? 0) + 1,
        key: crypto.randomUUID(),
      }));
    }
    void fetchBots();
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
  // 261206-frontend-redesign U2 (W4; BR2.1, BR2.11, BR2.13): the same screen with the look of the theme: the bots in a
  // Table inside its TableScroll, the native radios and select of today, the notices as Alert, a decorative Skeleton
  // next to the loading status of today.
  return (
    <BotsShell title={listText.title} testId="bots" tag={null}>
      {/* 261213-canvas-fidelity U3 (BR1.2, WebBots): one row of controls (the filter by mode, the filter by state, the
          counter and "Criar bot" on the right) that wraps below 1280 px; the intro of before is gone (BR1.5). */}
      <div className="flex flex-wrap items-end gap-3" data-testid="bots-controls">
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
        <div className={cn(fieldClasses, 'max-w-xs')}>
          <Label htmlFor="bots-filter">{text.stateFilter}</Label>
          <select
            id="bots-filter"
            value={filter}
            data-testid="bots-filter"
            className={nativeControlClasses.select}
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
        {page && (
          <p className="my-0 self-center text-sm tabular-nums" data-testid="bots-counter">
            {text.activeCounter(page.activeCount, page.activeLimit)}
          </p>
        )}
        <p className="my-0 xl:ml-auto">
          <Link href="/bots/new" data-testid="bots-create" className={buttonVariants()}>
            {text.create}
          </Link>
        </p>
      </div>
      {notice && (
        <p role="alert" className={noticeClasses('destructive')} data-testid="bots-notice">
          {notice}
        </p>
      )}
      {deletedNotice && (
        <p role="status" className={noticeClasses()} data-testid="bots-deleted-notice">
          {deletedNotice}
        </p>
      )}
      {undo && (
        <UndoToast
          key={undo.serial}
          name={undo.name}
          onUndo={() => undoDeletion(undo)}
          onDismiss={dismissUndo}
        />
      )}
      {deleting && (
        <DeleteBotDialog
          bot={deleting.bot}
          returnFocusTo={deleting.opener}
          onClose={() => setDeleting(null)}
          onDeleted={(result, message) => deleted(deleting.bot, result, message)}
          onStop={() => {
            const bot = deleting.bot;
            setDeleting(null);
            void run(bot, 'stop');
          }}
        />
      )}
      {load.kind === 'loading' && (
        <div className="grid gap-2">
          <p role="status" className="my-0 text-sm" data-testid="bots-loading">
            {text.loading}
          </p>
          <Skeleton className="h-9 w-full" />
          <Skeleton className="h-9 w-full" />
        </div>
      )}
      {load.kind === 'error' && (
        <Alert role="alert" variant="destructive" data-testid="bots-error">
          <AlertDescription className="text-card-foreground">
            <p>{text.error}</p>
            <Button
              type="button"
              variant="outline"
              data-testid="bots-retry"
              onClick={() => void fetchList()}
            >
              {text.retry}
            </Button>
          </AlertDescription>
        </Alert>
      )}
      {page && (
        <>
          {simulatedVisible && (
            <Alert role="note" data-testid="bots-disclaimer">
              <AlertDescription className="text-card-foreground">
                {listText.disclaimer}
              </AlertDescription>
            </Alert>
          )}
          {ownQuantityVisible && (
            <Alert
              role="status"
              aria-label={listText.ownQuantityNotice}
              data-testid="bots-own-quantity-notice"
            >
              <AlertDescription className="text-card-foreground">
                {listText.ownQuantityNotice}
              </AlertDescription>
            </Alert>
          )}
          {pnl.kind === 'failed' && page.items.length > 0 && (
            <Alert variant="warning" data-testid="bots-pnl-failed">
              <AlertDescription className="flex flex-wrap items-center gap-2 text-card-foreground">
                {listText.pnlUnavailable}{' '}
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  data-testid="bots-pnl-retry"
                  onClick={() => void fetchPnl()}
                >
                  {text.retry}
                </Button>
              </AlertDescription>
            </Alert>
          )}
          {page.items.length === 0 ? (
            <EmptyList
              mode={mode}
              filtered={filter !== ''}
              totalCount={page.totalCount}
              onShowAll={showAll}
            />
          ) : (
            // 261210-restyle-v2 U2 (W4; BR2.1, BR6.2): the table in the card of WebBots, still inside the TableScroll of
            // today, which drops its own border so the card draws the only one. 261213-canvas-fidelity U3 (BR1.2): the
            // card is the section "Lista de bots" and the region is "Tabela de bots", as in the canvas.
            <CardSection
              aria-label={text.listTable.card}
              className={TABLE_CARD_CLASSES}
              data-testid="bots-list-card"
            >
              <TableScroll
                label={text.listTable.region}
                testId="bots-list-scroll"
                className="rounded-lg border-0"
              >
                <Table data-testid="bots-list" className="min-w-[56rem]">
                  <TableHeader>
                    <TableRow>
                      <TableHead scope="col">{text.listTable.name}</TableHead>
                      <TableHead scope="col">{listText.modeColumn}</TableHead>
                      <TableHead scope="col">{text.listTable.state}</TableHead>
                      <TableHead scope="col">{text.listTable.selection}</TableHead>
                      <TableHead scope="col">{listText.pnlColumn}</TableHead>
                      <TableHead scope="col">{text.listTable.actions}</TableHead>
                    </TableRow>
                  </TableHeader>
                  <TableBody>
                    {page.items.map((bot) => (
                      <BotRow
                        key={bot.botId}
                        bot={bot}
                        zone={zone}
                        pnl={pnlOf(bot, byMode)}
                        onCommand={(command) => void run(bot, command)}
                        onDelete={(opener) => setDeleting({ bot, opener })}
                      />
                    ))}
                  </TableBody>
                </Table>
              </TableScroll>
            </CardSection>
          )}
        </>
      )}
    </BotsShell>
  );
}

/**
 * BR1.3 (AC2.3.4): the person without any bot and the list empty by a filter have different texts; "Ver todos os
 * bots" brings the filter back to "Todos" (the focus goes to its radio).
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
      <div data-testid="bots-empty" className={EMPTY_CLASSES}>
        <p className="my-0 flex items-center gap-2">
          <Inbox aria-hidden="true" className="size-4 text-muted-foreground" />
          {text.empty}
        </p>
        <Link href="/bots/new" data-testid="bots-create-first" className={buttonVariants()}>
          {text.createFirst}
        </Link>
      </div>
    );
  }
  if (mode === 'ALL') {
    return (
      <p data-testid="bots-empty-state" className={noticeClasses()}>
        {listText.emptyState}
      </p>
    );
  }
  return (
    <div data-testid="bots-empty-mode" className={EMPTY_CLASSES}>
      <p className="my-0">{mode === 'REAL' ? listText.emptyReal : listText.emptyPaper}</p>
      <Button type="button" variant="outline" data-testid="bots-show-all" onClick={onShowAll}>
        {listText.showAll}
      </Button>
    </div>
  );
}

/** 261210-restyle-v2 U2 (W4): the card around the table, with no padding of its own (the cells have theirs). */
const TABLE_CARD_CLASSES = 'gap-0 p-0 md:p-0';

/** The empty states of the list: a dashed card with the text and the main action (BR2.13). */
const EMPTY_CLASSES =
  'grid justify-items-start gap-3 rounded-lg border border-dashed border-border bg-card px-4 py-6 text-sm';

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

function LinePnlView({ pnl, botId }: { pnl: LinePnl; botId: string }) {
  const testId = `bots-pnl-${botId}`;
  if (pnl.kind === 'draft') {
    return <span data-testid={testId}>{listText.draftPnl}</span>;
  }
  if (pnl.kind === 'unavailable') {
    return <span data-testid={testId}>{listText.pnlUnavailable}</span>;
  }
  if (pnl.amount.status === 'UNKNOWN') {
    // 261210-restyle-v2 U2 (BR4.1, BR1.3): the unknown in the neutral badge, with the same test id, data-status and text
    // (the reason included); it wraps so a long reason never widens the page at 360 px (BR6.2).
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
  const word =
    sign === 'gain' ? modeMessages.gain : sign === 'loss' ? modeMessages.loss : modeMessages.zero;
  return (
    <span
      className={cn('font-mono tabular-nums', signColorClasses(sign))}
      data-testid={testId}
      data-sign={sign}
    >
      {pnl.kind === 'usd' ? formatUsd(value) : formatSol(value)}{' '}
      <span className="font-sans text-muted-foreground">({word})</span>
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
    <span data-testid={testId} data-kind={kind}>
      {botMessages.discovery.kinds[kind]}
    </span>
  );
}

function BotRow({
  bot,
  zone,
  pnl,
  onCommand,
  onDelete,
}: {
  bot: BotSummary;
  zone: string;
  pnl: LinePnl;
  onCommand: (command: BotCommand) => void;
  onDelete: (opener: HTMLElement | null) => void;
}) {
  const restart = resumesAtText(bot.resumesAt, zone);
  const draft = bot.state === 'DRAFT';
  // 261206-frontend-redesign U2 (BR2.1): one row of the Table per bot, with the cells of today's line: the column
  // headers carry "Modo" and "P&L", so the cells keep only their values; every data-testid and data-* stays.
  return (
    <TableRow data-testid={`bots-row-${bot.botId}`}>
      <TableCell className="font-medium [overflow-wrap:anywhere]">{bot.name}</TableCell>
      <TableCell>
        <span data-testid={`bots-mode-${bot.botId}`}>
          {bot.market === 'REAL' ? (
            <RealBadge testId={`bots-mode-badge-${bot.botId}`} />
          ) : (
            <SimulatedBadge testId={`bots-mode-badge-${bot.botId}`} />
          )}
        </span>
      </TableCell>
      <TableCell className="[overflow-wrap:anywhere]">
        {/* 261210-restyle-v2 U2 (BR1.1, BR1.2): the state in its badge, with the test id and the text of today; the
            reasons and the restart stay in text next to it. */}
        <BotStateBadge state={bot.state} testId={`bots-state-${bot.botId}`} />
        {bot.pauseReasons.length > 0 && (
          <span data-testid={`bots-reasons-${bot.botId}`} className="text-muted-foreground">
            : {reasonsText(bot.pauseReasons).join('; ')}
          </span>
        )}
        {restart && (
          <span data-testid={`bots-restart-${bot.botId}`} className="text-muted-foreground">
            {' '}
            ({restart})
          </span>
        )}
      </TableCell>
      <TableCell>
        <SelectionCell bot={bot} />
      </TableCell>
      <TableCell>
        <LinePnlView pnl={pnl} botId={bot.botId} />
      </TableCell>
      <TableCell>
        <div className={actionsClasses}>
          {/* 261213-canvas-fidelity U3 (BR1.5, BR2.9): "Retomar" takes a draft to the wizard; any other bot, a
              VALIDATED one included, is "Abrir" to its screen, which keeps "Retomar" for the wizard. */}
          <Link
            href={draft ? `/bots/new/${bot.botId}` : `/bots/${bot.botId}`}
            data-testid={`bots-open-${bot.botId}`}
            className={buttonVariants({ variant: 'outline', size: 'sm' })}
          >
            {draft ? text.resumeDraft : text.open}
          </Link>
          {validCommands(bot.state)
            .filter((command) => QUICK.includes(command))
            .map((command) => (
              <Button
                key={command}
                type="button"
                variant="outline"
                size="sm"
                data-testid={`bots-${command}-${bot.botId}`}
                onClick={() => onCommand(command)}
              >
                {command === 'pause' ? botMessages.detail.pause : botMessages.detail.resume}
              </Button>
            ))}
          <Button
            type="button"
            variant="ghost"
            size="sm"
            aria-label={deletionMessages.actionLabel(bot.name)}
            data-testid={`bots-delete-${bot.botId}`}
            onClick={(event) => onDelete(event.currentTarget)}
          >
            <Trash2 aria-hidden="true" />
            {deletionMessages.action}
          </Button>
        </div>
      </TableCell>
    </TableRow>
  );
}
