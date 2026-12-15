'use client';

import Link from 'next/link';
import { useParams, useRouter } from 'next/navigation';
import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react';
import {
  actionsClasses,
  dialogActionsClasses,
  dividedListClasses,
  mutedText,
  noticeClasses,
  sectionTitleClasses,
  subTitleClasses,
} from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { CardSection } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { cn } from '@/lib/utils';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type {
  BotCommand,
  BotDetail as BotDetailData,
  BotLimits,
  BotState,
  DayUsage,
  Decision,
  OrderRejection,
  PaperBotPnlLine,
  PaperTradePage,
  PauseReason,
  PnlTokenLine,
  RealBotPnlLine,
} from '@/lib/api/guest-api';
import { abbreviateMint, formatDecimal, formatInstant } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import { SimulatedBadge } from '@/components/SimulatedBadge';
import { RealBadge } from '@/features/real/components/RealBadge';
import { useSession } from '@/features/auth/SessionProvider';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { BotPnlLines } from '@/features/pnl/BotPnlLines';
import { BotTradesTable } from '@/features/pnl/BotTradesTable';
import { failureCode } from '@/features/pnl/by-mode';
import { PnlModeBlock, type BotLineLoad } from '@/features/pnl/PnlModeBlock';
import { botDetailModeMessages as modeText } from '@/features/bots/mode-messages';
import { BotsShell } from '@/features/bots/BotsShell';
import { compareDecimal } from '@/features/bots/decimal';
import { Dialog } from '@/features/bots/Dialog';
import { commandErrorText, fieldErrorsOf, isUnauthenticated } from '@/features/bots/errors';
import { fromForm, LimitFields, toForm, type LimitsForm } from '@/features/bots/LimitFields';
import { botMessages } from '@/features/bots/messages';
import { reasonsText, resumesAtText, validCommands } from '@/features/bots/states';
import { BotStateBadge } from '@/features/bots/BotStateBadge';
import { validateLimits, type FieldErrors } from '@/features/bots/validation';
import { BotFilterPanel } from '@/features/bots/BotFilterPanel';
import { EditSelectionButton, EditSelectionDialog } from '@/features/bots/EditSelectionDialog';
import { LastCycleTokens } from '@/features/bots/LastCycleTokens';
import { kindOf } from '@/features/bots/SelectionStep';
import { useDefaultFilter } from '@/features/bots/useDefaultFilter';
import { BotNotFound } from '@/features/bots/BotNotFound';
import { DeleteBotDialog } from '@/features/bots/DeleteBotDialog';
import { RealCloseDialog } from '@/features/bots/RealCloseDialog';
import { deletionMessages } from '@/features/bots/deletion-messages';
import { handOverUndo } from '@/features/bots/deletion-state';
import { BotSummaryCards, type BotPnlValue, type CardLoad } from '@/features/bots/BotSummaryCards';

const text = botMessages.detail;
/** 261206-frontend-redesign U2 (W7): a block inside a part of the bot screen, under its h3. */
const BLOCK_CLASSES = 'grid min-w-0 gap-2';

type Load =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'not-found' }
  | { kind: 'ready'; bot: BotDetailData };

/** 261121-paper-real-unico U3 (BR4.6): the line of the bot in the block of its mode of C4, since the start. */
type BotPnl =
  | { market: 'PAPER'; load: BotLineLoad<PaperBotPnlLine>; disclaimer?: string }
  | { market: 'REAL'; load: BotLineLoad<RealBotPnlLine> };

function browserTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone;
}

/**
 * S5, the bot screen (US4.4, US4.5, US4.10; BR6.1 to BR6.4): state and every pause reason in text, the restart time in
 * the person's time zone, only the valid commands, the limits in use with their version, the use of the UTC day, the
 * operations or "Nenhuma operação simulada até agora", the refused orders and the explained decisions. A command
 * answer is the confirmed state; on failure the screen keeps the last confirmed state and says so.
 */
export function BotDetail({ timeZone, now }: { timeZone?: string; now?: () => Date } = {}) {
  const zone = timeZone ?? browserTimeZone();
  const clock = now ?? (() => new Date());
  const params = useParams<{ botId: string }>();
  const botId = params.botId;
  const status = useRequireSession(`/bots/${botId}`);
  const api = useApi();
  const { expire } = useSession();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  // 261213-canvas-fidelity U3 (BR4.4, NFR13.2): the open positions of a PAPER bot as a load of their own; a failure of
  // getPnl is an error of the card, never zero positions.
  const [positions, setPositions] = useState<CardLoad<PnlTokenLine[]>>({ kind: 'loading' });
  // The single read of the orders of the bot (limit 1), lifted from TradesPanel: one per load of the bot.
  const [trades, setTrades] = useState<CardLoad<PaperTradePage>>({ kind: 'loading' });
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [dialog, setDialog] = useState<'stop' | 'limits' | 'selection' | 'delete' | 'close' | null>(
    null,
  );
  const [revision, setRevision] = useState(0);
  const router = useRouter();
  const deleteButton = useRef<HTMLButtonElement>(null);
  const stopButton = useRef<HTMLButtonElement>(null);
  const limitsButton = useRef<HTMLButtonElement>(null);
  const selectionButton = useRef<HTMLButtonElement>(null);
  const [botPnl, setBotPnl] = useState<BotPnl | null>(null);
  // 261201-bot-delete-discovery U1 (BR1.5): the default filter, read only for a bot in the automatic discovery.
  const filter = useDefaultFilter(
    load.kind === 'ready' && kindOf(load.bot.tokenSelection) === 'DISCOVERY',
  );

  /**
   * 261121-paper-real-unico U3 (BR4.6, BR2.8): the result of the bot is ITS line in the block of its mode of C4, with
   * `period=ALL` (the same computation of the U2, never a sum of the lines); no line yet is "—".
   */
  const fetchBotPnl = useCallback(
    async (market: 'PAPER' | 'REAL') => {
      setBotPnl(
        market === 'PAPER'
          ? { market, load: { kind: 'loading' } }
          : { market, load: { kind: 'loading' } },
      );
      try {
        const answer = await api.getPnlByMode({ market });
        if (market === 'PAPER') {
          const block = answer.paper;
          if (block === undefined || block.status !== 'AVAILABLE') {
            setBotPnl({
              market,
              load: { kind: 'error', code: block?.correlationId ?? 'SERVICE_UNAVAILABLE' },
            });
            return;
          }
          const line = block.bots.find((entry) => entry.botId === botId);
          setBotPnl({
            market,
            load: line ? { kind: 'ready', block: line } : { kind: 'none' },
            disclaimer: block.disclaimer,
          });
          return;
        }
        const block = answer.real;
        if (block === undefined || block.status !== 'AVAILABLE') {
          setBotPnl({
            market,
            load: { kind: 'error', code: block?.correlationId ?? 'SERVICE_UNAVAILABLE' },
          });
          return;
        }
        const line = block.bots.find((entry) => entry.botId === botId);
        setBotPnl({ market, load: line ? { kind: 'ready', block: line } : { kind: 'none' } });
      } catch (failure) {
        if (isUnauthenticated(failure)) {
          expire();
          return;
        }
        setBotPnl(
          market === 'PAPER'
            ? { market, load: { kind: 'error', code: failureCode(failure) } }
            : { market, load: { kind: 'error', code: failureCode(failure) } },
        );
      }
    },
    [api, botId, expire],
  );

  /** The open positions of a PAPER bot (the report of today, read by getPnl); a failure is the error of the card. */
  const fetchPositions = useCallback(
    async (bot: Pick<BotDetailData, 'activatedAt' | 'updatedAt'>) => {
      setPositions({ kind: 'loading' });
      try {
        const report = await api.getPnl({
          from: bot.activatedAt ?? bot.updatedAt,
          to: new Date(clock().getTime() + 60_000).toISOString(),
          botId,
        });
        setPositions({ kind: 'ready', value: report.byToken.filter(isOpen) });
      } catch (failure) {
        if (isUnauthenticated(failure)) {
          expire();
          return;
        }
        setPositions({ kind: 'error' });
      }
    },
    // The clock is a test seam; the read depends on the bot and the session only.
    // eslint-disable-next-line react-hooks/exhaustive-deps
    [api, botId, expire],
  );

  const fetchBot = useCallback(async () => {
    try {
      const bot = await api.getBot(botId);
      setLoad({ kind: 'ready', bot });
      void fetchBotPnl(bot.market);
      if (bot.market === 'REAL') {
        // The REAL bot has no simulated positions; its lines come from C5 (no getPnl, BR4.4, deviation 32).
        setPositions({ kind: 'ready', value: [] });
        return;
      }
      await fetchPositions(bot);
    } catch (failure) {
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
  }, [api, botId, expire, fetchBotPnl, fetchPositions]);

  useEffect(() => {
    if (status === 'authenticated') {
      void fetchBot();
    }
  }, [status, fetchBot]);

  /** BR4.4: the orders of a PAPER bot, `limit: 1`; the card uses the `total` of the page, never its size. */
  const fetchTrades = useCallback(async () => {
    setTrades({ kind: 'loading' });
    try {
      setTrades({ kind: 'ready', value: await api.listBotTrades(botId, { limit: 1 }) });
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setTrades({ kind: 'error' });
    }
  }, [api, botId, expire]);

  // NFR13.3: one read when the bot opens and one after each command that raises the revision; never in the REAL.
  const market = load.kind === 'ready' ? load.bot.market : null;
  useEffect(() => {
    if (market === 'PAPER') {
      void fetchTrades();
    }
  }, [market, revision, fetchTrades]);

  async function run(command: BotCommand) {
    setBusy(true);
    setNotice(null);
    setDialog(null);
    try {
      await api.runBotCommand(botId, command);
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setNotice(commandErrorText(failure));
    }
    await fetchBot();
    setRevision((value) => value + 1);
    setBusy(false);
  }

  if (load.kind !== 'ready') {
    return (
      <BotsShell title={botMessages.listTitle} testId="bot">
        {load.kind === 'loading' && (
          <div className="grid gap-2">
            <p role="status" className="my-0 text-sm" data-testid="bot-loading">
              {text.loading}
            </p>
            <Skeleton className="h-24 w-full" />
            <Skeleton className="h-40 w-full" />
          </div>
        )}
        {/* 261121-paper-real-unico U3 (BR8.2, AC3.10.3): only the sentence and the way back, no data at all.
            261201-bot-delete-discovery U2 (M11, BR7.4): the same screen for a deleted bot. */}
        {load.kind === 'not-found' && <BotNotFound />}
        {load.kind === 'error' && (
          <div role="alert" className={noticeClasses('destructive')} data-testid="bot-error">
            <p>{text.error}</p>
            <button
              type="button"
              className={buttonVariants({ variant: 'outline' })}
              data-testid="bot-retry"
              onClick={() => void fetchBot()}
            >
              {botMessages.retry}
            </button>
          </div>
        )}
      </BotsShell>
    );
  }

  const { bot } = load;
  const state = bot.state as BotState;
  const reasons = bot.pauseReasons as PauseReason[];
  const restart = resumesAtText(bot.resumesAt, zone);
  const commands = validCommands(state).filter((command) => command !== 'start');
  const limitsEditable = state === 'ACTIVE' || state === 'PAUSED';
  const real = bot.market === 'REAL';
  // 261121-paper-real-unico U3 (BR9.3): the badge of the mode next to the name; "MODO PAPER (simulado)" is gone.
  const badge = real ? (
    <RealBadge testId="bot-mode-badge" />
  ) : (
    <SimulatedBadge testId="bot-mode-badge" />
  );
  // 261206-frontend-redesign U2 (W7; BR2.3, BR2.4; decision Q1): one page, no tabs. 261213-canvas-fidelity U3 (BR4.1 to
  // BR4.8; WebBot): the section "Estado do bot", the summary cards, "Filtros em uso" next to "Tokens do último ciclo"
  // from 1280 px, then the parts result, limits and activity of today; the bar of shortcuts is gone. A part shows when
  // at least one of its items shows.
  const usageVisible = !real && state !== 'DRAFT' && state !== 'VALIDATED';
  const parts = {
    result: botPnl !== null || real,
    limits: Boolean(bot.limits) || usageVisible,
  };
  const kind = kindOf(bot.tokenSelection);
  const kindLabel = botMessages.discovery.kinds[kind] ?? kind;
  const emptyDraft =
    state === 'DRAFT' &&
    (bot.tokenSelection.tokens ?? []).length === 0 &&
    (bot.tokenSelection.rules ?? []).length === 0;
  const pnlCard = pnlCardOf(botPnl);
  return (
    <BotsShell title={bot.name} testId="bot" tag={badge}>
      {/* 261210-restyle-v2 U2 (W7; BR1.1, BR1.2, BR2.1): the header of WebBot in its own card; "Estado:", the reasons
          and the restart stay in text where they were, and only the state itself is the badge of its variant, with the
          test id and the exact text of today. 261213-canvas-fidelity U3 (BR4.2, BR4.3, BR4.8): the section "Estado do
          bot" also holds the line of the selection and of the cycle, the mode line, the notice and the paused warning. */}
      <CardSection
        aria-label={botMessages.detailCanvas.stateSection}
        data-testid="bot-header"
        className="gap-3"
      >
        <p className="my-0 leading-8 [overflow-wrap:anywhere]">
          {text.state}:{' '}
          <BotStateBadge
            state={state}
            testId="bot-state"
            size="highlight"
            className="align-middle"
          />
          {reasons.length > 0 && (
            <span data-testid="bot-reasons">: {reasonsText(reasons).join('; ')}</span>
          )}
          {restart && (
            <span data-testid="bot-restart" className="text-muted-foreground">
              {' '}
              ({restart})
            </span>
          )}
        </p>
        <p className={mutedText} data-testid="bot-selection-line">
          {emptyDraft
            ? kindLabel
            : botMessages.detailCanvas.selectionLine(
                kindLabel,
                botMessages.detailCanvas.cycleEvery,
              )}
        </p>
        <p data-testid="bot-mode-line" className="my-0 text-sm">
          {modeText.modeLine(modeText.modes[bot.market] ?? bot.market)}
        </p>
        {state === 'VALIDATED' && (
          <p className="my-0">
            <Link
              href={`/bots/new/${bot.botId}`}
              data-testid="bot-open-wizard"
              className={buttonVariants({ variant: 'outline' })}
            >
              {botMessages.resumeDraft}
            </Link>
          </p>
        )}
        <div data-testid="bot-controls" className={actionsClasses}>
          {commands.map((command) => (
            <button
              key={command}
              ref={command === 'stop' ? stopButton : undefined}
              type="button"
              className={buttonVariants(command === 'stop' ? { variant: 'outline' } : {})}
              disabled={busy}
              data-testid={`bot-${command}`}
              onClick={() => (command === 'stop' ? setDialog('stop') : void run(command))}
            >
              {busy ? text.working : commandLabel(command)}
            </button>
          ))}
          {limitsEditable && (
            <button
              ref={limitsButton}
              type="button"
              className={buttonVariants({ variant: 'outline' })}
              disabled={busy}
              data-testid="bot-edit-limits"
              onClick={() => setDialog('limits')}
            >
              {text.editLimits}
            </button>
          )}
          <EditSelectionButton
            ref={selectionButton}
            state={state}
            busy={busy}
            onOpen={() => setDialog('selection')}
          />
          <button
            ref={deleteButton}
            type="button"
            className={buttonVariants({ variant: 'ghost' })}
            disabled={busy}
            data-testid="bot-delete"
            onClick={() => setDialog('delete')}
          >
            {deletionMessages.action}
          </button>
        </div>
        {notice && (
          <p role="alert" className={noticeClasses('destructive')} data-testid="bot-notice">
            {notice}
          </p>
        )}
        {state === 'PAUSED' && positions.kind === 'ready' && positions.value.length > 0 && (
          <p className={noticeClasses('warning')} data-testid="bot-paused-positions">
            {text.pausedPositions}
          </p>
        )}
      </CardSection>
      {real ? (
        <BotSummaryCards market="REAL" pnl={pnlCard} onRetryPnl={() => void fetchBotPnl('REAL')} />
      ) : (
        <BotSummaryCards
          market="PAPER"
          virtualBalance={bot.virtualBalance}
          pnl={pnlCard}
          positions={
            positions.kind === 'ready'
              ? { kind: 'ready', value: positions.value.length }
              : positions
          }
          orders={trades.kind === 'ready' ? { kind: 'ready', value: trades.value.total } : trades}
          onRetryPnl={() => void fetchBotPnl('PAPER')}
          onRetryPositions={() => void fetchPositions(bot)}
          onRetryOrders={() => void fetchTrades()}
        />
      )}
      {/* BR4.5, BR4.6: "Filtros em uso" next to "Tokens do último ciclo" from 1280 px, each with its own h2. */}
      <div className="grid min-w-0 gap-4 xl:grid-cols-2">
        <CardSection aria-labelledby="bot-filters-title" data-testid="bot-filters-card">
          <h2 id="bot-filters-title" className={sectionTitleClasses}>
            {botMessages.detailCanvas.filtersInUse}
          </h2>
          <BotFilterPanel bot={bot} filter={filter.load} onRetry={filter.retry} />
        </CardSection>
        {state !== 'DRAFT' && (
          <LastCycleTokens
            key={`cycle-${revision}`}
            botId={botId}
            timeZone={zone}
            discovery={kind === 'DISCOVERY'}
          />
        )}
      </div>
      {parts.result && (
        <DetailPartCard part="result">
          {botPnl && botPnl.market === 'PAPER' && (
            <PnlModeBlock
              variant="bot"
              market="PAPER"
              heading={modeText.pnlHeading}
              testId="bot-pnl"
              load={botPnl.load}
              disclaimer={botPnl.disclaimer}
              onRetry={() => void fetchBotPnl('PAPER')}
            >
              <p className={mutedText}>{modeText.sinceStart}</p>
            </PnlModeBlock>
          )}
          {botPnl && botPnl.market === 'REAL' && (
            <PnlModeBlock
              variant="bot"
              market="REAL"
              heading={modeText.pnlHeading}
              testId="bot-pnl"
              load={botPnl.load}
              onRetry={() => void fetchBotPnl('REAL')}
            >
              <p className={mutedText}>{modeText.sinceStart}</p>
            </PnlModeBlock>
          )}
          {real && (
            <BotPnlLines
              botId={bot.botId}
              botName={bot.name}
              timeZone={zone}
              onNotFound={() => setLoad({ kind: 'not-found' })}
            />
          )}
        </DetailPartCard>
      )}
      {parts.limits && (
        <DetailPartCard part="limits">
          {bot.limits && <LimitsInUse limits={bot.limits} version={bot.limitsVersion} />}
          {usageVisible && (
            <DayUsagePanel key={`usage-${revision}`} botId={botId} limits={bot.limits} />
          )}
        </DetailPartCard>
      )}
      <DetailPartCard part="activity">
        {!real && <StaleDataNotice key={`stale-${revision}`} botId={botId} timeZone={zone} />}
        {!real && (
          <TradesPanel key={`trades-${revision}`} bot={bot} trades={trades} timeZone={zone} />
        )}
        {!real && <RejectionsPanel botId={botId} timeZone={zone} />}
        <DecisionsList key={`decisions-${revision}`} botId={botId} timeZone={zone} />
      </DetailPartCard>
      {dialog === 'stop' && (
        <StopConfirmDialog
          positions={positions.kind === 'ready' ? positions.value : []}
          returnFocusTo={stopButton.current}
          onCancel={() => setDialog(null)}
          onConfirm={() => void run('stop')}
        />
      )}
      {dialog === 'delete' && (
        <DeleteBotDialog
          bot={bot}
          returnFocusTo={deleteButton.current}
          onClose={() => setDialog(null)}
          onDeleted={(result, message) => {
            setDialog(null);
            // BR7.2: the notice "Desfazer" lives on the list; the screen of the bot hands it over and goes there.
            if (result.outcome === 'MARKED' && !message) {
              handOverUndo({ botId: bot.botId, name: bot.name });
            }
            router.push('/bots');
          }}
          onStop={() => setDialog('stop')}
          onClosePositions={real ? () => setDialog('close') : undefined}
        />
      )}
      {dialog === 'close' && (
        <RealCloseDialog
          botId={bot.botId}
          openRequestId={bot.openCloseRequestId ?? null}
          returnFocusTo={deleteButton.current}
          onClose={() => {
            setDialog(null);
            void fetchBot().then(() => setRevision((value) => value + 1));
          }}
          onDeleteBot={() => setDialog('delete')}
        />
      )}
      {dialog === 'selection' && (
        <EditSelectionDialog
          bot={bot}
          returnFocusTo={selectionButton.current}
          onCancel={() => setDialog(null)}
          onSaved={() => {
            setDialog(null);
            void fetchBot().then(() => setRevision((value) => value + 1));
          }}
        />
      )}
      {dialog === 'limits' && bot.limits && (
        <LimitsEditDialog
          botId={botId}
          limits={bot.limits}
          returnFocusTo={limitsButton.current}
          onCancel={() => setDialog(null)}
          onSaved={() => {
            setDialog(null);
            void fetchBot().then(() => setRevision((value) => value + 1));
          }}
        />
      )}
    </BotsShell>
  );
}

type DetailPartKey = keyof typeof botMessages.detailParts & DetailPartName;
type DetailPartName = 'result' | 'limits' | 'activity';

/** The id of the h2 of a part (`bot-part-<part>`), kept from the time of the shortcuts. */
function partId(part: DetailPartName): string {
  return `bot-part-${part}`;
}

/**
 * 261213-canvas-fidelity U3 (BR4.4): the card "P&L" from the line of the bot in the block of its mode (fetchBotPnl):
 * no line yet is "—", an error stays an error, never zero.
 */
function pnlCardOf(botPnl: BotPnl | null): CardLoad<BotPnlValue> {
  if (botPnl === null || botPnl.load.kind === 'loading') {
    return { kind: 'loading' };
  }
  if (botPnl.load.kind === 'error') {
    return { kind: 'error' };
  }
  if (botPnl.market === 'PAPER') {
    return {
      kind: 'ready',
      value: {
        market: 'PAPER',
        amount: botPnl.load.kind === 'ready' ? botPnl.load.block.total : null,
      },
    };
  }
  return {
    kind: 'ready',
    value: {
      market: 'REAL',
      amount: botPnl.load.kind === 'ready' ? botPnl.load.block.totalLamports : null,
    },
  };
}

/**
 * 261206-frontend-redesign U2 (W7; BR2.3, BR2.4): one part of the bot screen, a Card named by its h2 (tabIndex -1 keeps
 * it a target of a link #bot-part-<part>), with the global focus outline; scroll-mt leaves room above it.
 */
function DetailPartCard({ part, children }: { part: DetailPartKey; children: ReactNode }) {
  const id = partId(part);
  return (
    <CardSection aria-labelledby={id} data-testid={`bot-part-card-${part}`}>
      <h2 id={id} tabIndex={-1} className={cn(sectionTitleClasses, 'scroll-mt-20')}>
        {botMessages.detailParts[part]}
      </h2>
      {children}
    </CardSection>
  );
}

function commandLabel(command: BotCommand): string {
  switch (command) {
    case 'pause':
      return text.pause;
    case 'resume':
      return text.resume;
    case 'stop':
      return text.stop;
    default:
      return botMessages.wizard.start;
  }
}

/** A token line of the P&L that still has a position: an unknown or a non-zero unrealized result. */
function isOpen(line: PnlTokenLine): boolean {
  return line.unrealized.status === 'UNKNOWN' || compareDecimal(line.unrealized.value, '0') !== 0;
}

function LimitsInUse({ limits, version }: { limits: BotLimits; version?: number }) {
  return (
    <section aria-labelledby="bot-limits-title" data-testid="bot-limits" className={BLOCK_CLASSES}>
      <h3 id="bot-limits-title" className={subTitleClasses}>
        {text.limits}
      </h3>
      {version !== undefined && <p className={mutedText}>{text.limitsVersion(version)}</p>}
      <dl className="my-0 grid gap-2 text-sm sm:grid-cols-2">
        {(Object.keys(limits) as (keyof BotLimits)[]).map((field) => {
          const spec = botMessages.limitFields[field] as { label: string; unit: string };
          const value = limits[field];
          return (
            <div key={field} className="grid min-w-0 gap-0.5">
              <dt className="text-muted-foreground">{spec.label}</dt>
              <dd data-testid={`bot-limit-${field}`} className="m-0 font-mono tabular-nums">
                {typeof value === 'string' ? formatDecimal(value) : value} {spec.unit}
              </dd>
            </div>
          );
        })}
      </dl>
    </section>
  );
}

/** Exposure and loss of the UTC day against the limits (AC4.4.2); before the start there is no use to show. */
function DayUsagePanel({ botId, limits }: { botId: string; limits?: BotLimits }) {
  const api = useApi();
  const [usage, setUsage] = useState<DayUsage | null | 'unavailable'>(null);

  useEffect(() => {
    api
      .getDayUsage(botId)
      .then(setUsage)
      .catch(() => setUsage('unavailable'));
  }, [api, botId]);

  return (
    <section
      aria-labelledby="bot-usage-title"
      data-testid="bot-day-usage"
      className={BLOCK_CLASSES}
    >
      <h3 id="bot-usage-title" className={subTitleClasses}>
        {text.dayUsage}
      </h3>
      {usage === 'unavailable' && (
        <p data-testid="bot-day-usage-unavailable" className={mutedText}>
          {text.dayUsageUnavailable}
        </p>
      )}
      {usage && usage !== 'unavailable' && limits && (
        <>
          <p data-testid="bot-day-exposure" className="my-0 text-sm tabular-nums">
            {text.exposure(formatDecimal(usage.exposure), formatDecimal(limits.maxTotalExposure))}
          </p>
          <p data-testid="bot-day-loss" className="my-0 text-sm tabular-nums">
            {text.dayLoss(formatDecimal(usage.dayLoss), formatDecimal(limits.maxDailyLoss))}
          </p>
        </>
      )}
    </section>
  );
}

/** The last decision did not trade because the market data is stale: the screen says so, with the time (BR9.1). */
function StaleDataNotice({ botId, timeZone }: { botId: string; timeZone: string }) {
  const api = useApi();
  const [stale, setStale] = useState<Decision | null>(null);

  useEffect(() => {
    api
      .listBotDecisions(botId, { limit: 1 })
      .then((page) => {
        const last = page.items[0];
        setStale(last && last.noTradeReason === 'STALE_DATA' ? last : null);
      })
      .catch(() => setStale(null));
  }, [api, botId]);

  if (!stale) {
    return null;
  }
  const observed = stale.inputs
    .map((input) => input.observedAt)
    .filter((value): value is string => typeof value === 'string')
    .sort()
    .pop();
  return (
    <p role="status" className={noticeClasses('warning')} data-testid="bot-stale">
      {observed ? text.stale(formatInstant(observed, timeZone)) : text.staleUnknownTime}
    </p>
  );
}

/** The operations of the bot, or the empty sentence with the rules in use (AC4.10.4). */
/**
 * The orders of the bot or, without any, the rules in use. 261213-canvas-fidelity U3 (BR4.4, NFR13.3): the read of the
 * orders (limit 1) lives in BotDetail and comes here ready; a failure keeps the rule of before (the table, with its own
 * error), and the table shows when `total` is above zero.
 */
function TradesPanel({
  bot,
  trades,
  timeZone,
}: {
  bot: BotDetailData;
  trades: CardLoad<PaperTradePage>;
  timeZone: string;
}) {
  if (trades.kind === 'loading') {
    return null;
  }
  if (trades.kind === 'error' || trades.value.total > 0) {
    return <BotTradesTable botId={bot.botId} timeZone={timeZone} />;
  }
  const tokens = bot.tokenSelection.tokens ?? [];
  const rules = bot.tokenSelection.rules ?? [];
  return (
    <section data-testid="bot-no-trades" className={BLOCK_CLASSES}>
      <p className="my-0 text-sm">{text.noTrades}</p>
      <h3 className={subTitleClasses}>{text.rulesInUse}</h3>
      <ul data-testid="bot-rules" className="my-0 grid list-disc gap-1 pl-5 text-sm">
        {tokens.map((token) => (
          <li key={token.mint}>{abbreviateMint(token.mint)}</li>
        ))}
        {rules.map((rule, index) => (
          <li key={index}>
            {botMessages.wizard.ruleFields[rule.field]}{' '}
            {botMessages.wizard.operators[rule.operator]} {formatDecimal(rule.value)}
          </li>
        ))}
        {Object.entries(bot.parameters).map(([key, value]) => (
          <li key={key}>
            {key}: {formatDecimal(value)}
          </li>
        ))}
      </ul>
    </section>
  );
}

/**
 * The refused orders of the bot (C21 of U6), opened on demand: a 404 means no rejection of this person and shows
 * "Nenhuma recusa."; DUPLICATE shows "decisão já avaliada".
 */
function RejectionsPanel({ botId, timeZone }: { botId: string; timeZone: string }) {
  const api = useApi();
  const [state, setState] = useState<
    | { kind: 'closed' }
    | { kind: 'loading' }
    | { kind: 'error' }
    | { kind: 'ready'; items: OrderRejection[] }
  >({ kind: 'closed' });

  async function open() {
    setState({ kind: 'loading' });
    try {
      const page = await api.listBotRejections(botId, { limit: 20 });
      setState({ kind: 'ready', items: page.items });
    } catch (failure) {
      setState(
        failure instanceof ApiError && failure.status === 404
          ? { kind: 'ready', items: [] }
          : { kind: 'error' },
      );
    }
  }

  return (
    <section
      aria-labelledby="bot-rejections-title"
      data-testid="bot-rejections"
      className={BLOCK_CLASSES}
    >
      <h3 id="bot-rejections-title" className={subTitleClasses}>
        {text.rejections}
      </h3>
      {state.kind === 'closed' && (
        <button
          type="button"
          className={cn(buttonVariants({ variant: 'outline', size: 'sm' }), 'justify-self-start')}
          data-testid="bot-rejections-open"
          onClick={() => void open()}
        >
          {text.showRejections}
        </button>
      )}
      {state.kind === 'loading' && (
        <p role="status" className="my-0 text-sm">
          {botMessages.loading}
        </p>
      )}
      {state.kind === 'error' && (
        <p role="alert" className={noticeClasses('destructive')} data-testid="bot-rejections-error">
          {text.rejectionsError}
        </p>
      )}
      {state.kind === 'ready' && state.items.length === 0 && (
        <p data-testid="bot-rejections-empty" className="my-0 text-sm">
          {text.noRejections}
        </p>
      )}
      {state.kind === 'ready' && state.items.length > 0 && (
        <ul
          data-testid="bot-rejections-list"
          className={cn(dividedListClasses, 'text-sm [&>li]:py-2')}
        >
          {state.items.map((rejection) => (
            <li key={rejection.decisionId} data-testid={`bot-rejection-${rejection.decisionId}`}>
              {formatInstant(rejection.evaluatedAt, timeZone)}:{' '}
              {rejection.reasons
                .map((reason) => text.rejectionReasons[reason] ?? reason)
                .join('; ')}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

/** The explained decisions of the bot, newest first, with "Carregar mais" (US4.5). */
function DecisionsList({ botId, timeZone }: { botId: string; timeZone: string }) {
  const api = useApi();
  const [items, setItems] = useState<Decision[]>([]);
  const [cursor, setCursor] = useState<string | null>(null);
  const [state, setState] = useState<'loading' | 'error' | 'ready'>('loading');

  const fetchPage = useCallback(
    async (after: string | null) => {
      setState('loading');
      try {
        const page = await api.listBotDecisions(botId, { cursor: after, limit: 20 });
        setItems((current) => (after ? [...current, ...page.items] : page.items));
        setCursor(page.nextCursor);
        setState('ready');
      } catch {
        setState('error');
      }
    },
    [api, botId],
  );

  useEffect(() => {
    void fetchPage(null);
  }, [fetchPage]);

  return (
    <section
      aria-labelledby="bot-decisions-title"
      data-testid="bot-decisions"
      className={BLOCK_CLASSES}
    >
      <h3 id="bot-decisions-title" className={subTitleClasses}>
        {text.decisions}
      </h3>
      {state === 'error' && (
        <p role="alert" className={noticeClasses('destructive')} data-testid="bot-decisions-error">
          {text.decisionsError}
        </p>
      )}
      {state === 'ready' && items.length === 0 && (
        <p data-testid="bot-decisions-empty" className="my-0 text-sm">
          {text.noDecisions}
        </p>
      )}
      <ol data-testid="bot-decisions-list" className={cn(dividedListClasses, 'text-sm')}>
        {items.map((decision) => (
          <li
            key={decision.decisionId}
            data-testid={`bot-decision-${decision.decisionId}`}
            className="grid gap-1 py-3 [overflow-wrap:anywhere] [&_p]:my-0"
          >
            <p>
              <strong className="font-semibold">
                {text.actions[decision.action] ?? decision.action}
              </strong>{' '}
              —{' '}
              <span className="text-muted-foreground tabular-nums">
                {formatInstant(decision.createdAt, timeZone)}
              </span>
              {decision.tokenMint && <> — {abbreviateMint(decision.tokenMint)}</>}
            </p>
            <p>{decision.summary}</p>
            {decision.factors.length > 0 && (
              <ul className="my-0 grid list-disc gap-0.5 pl-5 text-muted-foreground">
                {decision.factors.map((factor, index) => (
                  <li key={`${factor.name}-${index}`}>
                    {factor.label ?? factor.name}:{' '}
                    {factor.value.status === 'KNOWN' && factor.value.value !== undefined
                      ? formatDecimal(factor.value.value)
                      : messages.pnl.unknown}
                    {factor.threshold !== undefined && ` (${formatDecimal(factor.threshold)})`}{' '}
                    <span data-testid={`bot-factor-${decision.decisionId}-${index}`}>
                      {factor.satisfied ? `✓ ${text.satisfied}` : `✗ ${text.notSatisfied}`}
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </li>
        ))}
      </ol>
      {state === 'ready' && cursor && (
        <button
          type="button"
          className={cn(buttonVariants({ variant: 'outline' }), 'justify-self-start')}
          data-testid="bot-decisions-more"
          onClick={() => void fetchPage(cursor)}
        >
          {text.loadMore}
        </button>
      )}
    </section>
  );
}

/** The confirmation of "Encerrar" with the open positions (AC4.3.4); Esc or "Cancelar" changes nothing. */
function StopConfirmDialog({
  positions,
  returnFocusTo,
  onCancel,
  onConfirm,
}: {
  positions: PnlTokenLine[];
  returnFocusTo: HTMLElement | null;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  const dialogText = botMessages.stopDialog;
  return (
    <Dialog
      title={dialogText.title}
      testId="bot-stop-dialog"
      onClose={onCancel}
      returnFocusTo={returnFocusTo}
    >
      <p>{dialogText.intro}</p>
      {positions.length === 0 ? (
        <p data-testid="bot-stop-no-positions">{dialogText.noPositions}</p>
      ) : (
        <ul
          data-testid="bot-stop-positions"
          className="my-0 grid list-disc gap-1 pl-5 font-mono text-sm"
        >
          {positions.map((line) => (
            <li key={line.mint}>{abbreviateMint(line.mint)}</li>
          ))}
        </ul>
      )}
      <div className={dialogActionsClasses}>
        <button
          type="button"
          className={buttonVariants({ variant: 'outline' })}
          data-testid="bot-stop-cancel"
          onClick={onCancel}
        >
          {dialogText.cancel}
        </button>
        <button
          type="button"
          className={buttonVariants({ variant: 'destructive' })}
          data-testid="bot-stop-confirm"
          onClick={onConfirm}
        >
          {dialogText.confirm}
        </button>
      </div>
    </Dialog>
  );
}

/** A new version of the limits (BR5.1): validated here, repeated by the server; the errors stay next to the fields. */
function LimitsEditDialog({
  botId,
  limits,
  returnFocusTo,
  onCancel,
  onSaved,
}: {
  botId: string;
  limits: BotLimits;
  returnFocusTo: HTMLElement | null;
  onCancel: () => void;
  onSaved: () => void;
}) {
  const api = useApi();
  const dialogText = botMessages.limitsDialog;
  const [form, setForm] = useState<LimitsForm>(toForm(limits));
  const [errors, setErrors] = useState<FieldErrors>({});
  const [notice, setNotice] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  async function save() {
    const body = fromForm(form);
    const local = validateLimits(body);
    if (Object.keys(local).length > 0) {
      setErrors(local);
      return;
    }
    setSaving(true);
    setErrors({});
    setNotice(null);
    try {
      await api.changeBotLimits(botId, body);
      onSaved();
    } catch (failure) {
      const fields = fieldErrorsOf(failure);
      setErrors(fields);
      if (Object.keys(fields).length === 0) {
        setNotice(commandErrorText(failure));
      }
      setSaving(false);
    }
  }

  return (
    <Dialog
      title={dialogText.title}
      testId="bot-limits-dialog"
      onClose={onCancel}
      returnFocusTo={returnFocusTo}
    >
      <p>{dialogText.intro}</p>
      {notice && (
        <p role="alert" className={noticeClasses('destructive')} data-testid="bot-limits-notice">
          {notice}
        </p>
      )}
      <LimitFields
        form={form}
        errors={errors}
        testId="bot-limits-form"
        onChange={(field, value) => setForm({ ...form, [field]: value })}
      />
      <div className={dialogActionsClasses}>
        <button
          type="button"
          className={buttonVariants({ variant: 'outline' })}
          data-testid="bot-limits-cancel"
          onClick={onCancel}
        >
          {dialogText.cancel}
        </button>
        <button
          type="button"
          className={buttonVariants()}
          disabled={saving}
          data-testid="bot-limits-save"
          onClick={() => void save()}
        >
          {saving ? botMessages.wizard.saving : dialogText.confirm}
        </button>
      </div>
    </Dialog>
  );
}
