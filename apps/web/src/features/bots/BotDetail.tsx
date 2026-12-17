'use client';

import Link from 'next/link';
import { useParams, useRouter } from 'next/navigation';
import { useCallback, useEffect, useRef, useState } from 'react';
import { CanvasButton, canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { CanvasDialogFooter } from '@/components/ui/canvas-dialog';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type {
  BotCommand,
  BotDetail as BotDetailData,
  BotLimits,
  BotState,
  PaperBotPnlLine,
  PaperTradePage,
  PauseReason,
  PnlTokenLine,
  RealBotPnlLine,
} from '@/lib/api/guest-api';
import { abbreviateMint } from '@/lib/format/format';
import { SimulatedBadge } from '@/components/SimulatedBadge';
import { RealBadge } from '@/features/real/components/RealBadge';
import { useSession } from '@/features/auth/SessionProvider';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { failureCode } from '@/features/pnl/by-mode';
import type { BotLineLoad } from '@/features/pnl/PnlModeBlock';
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

type Load =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'not-found' }
  | { kind: 'ready'; bot: BotDetailData };

/** 261121-paper-real-unico U3 (BR4.6): the line of the bot in the block of its mode of C4, since the start. */
type BotPnl =
  | { market: 'PAPER'; load: BotLineLoad<PaperBotPnlLine> }
  | { market: 'REAL'; load: BotLineLoad<RealBotPnlLine> };

function browserTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone;
}

/**
 * S5, the bot screen (US4.4, US4.5; BR6.1 to BR6.4): state and every pause reason in text, the restart time in the
 * person's time zone and only the valid commands. A command answer is the confirmed state; on failure the screen keeps
 * the last confirmed state and says so.
 *
 * 261216-web-canvas-fidelity U3 (F7; BR3.7, BR3.12, BR3.13, BR3.20; Q4, Q13, D3-3, D3-12; board WebBot): rebuilt from
 * its board. The h1 is the name of the bot with the badge of its mode. The card "Estado do bot" has the badge of the
 * state (with the reasons and the restart in text), "Seleção · ciclo a cada 5 min" and, at the end, Pausar or Retomar,
 * Encerrar, "Editar limites" and "Editar seleção" (borders; D3-3: no other way to them) and Excluir (text in the color
 * of an error). Then the four numbers, "Filtros em uso" with every rule in a chip and "Tokens do último ciclo" with
 * Token, Liquidez and Holders, side by side from 1280 px (300 px and the rest). The dialogs of the bot (Encerrar,
 * Excluir, the limits, the selection and the closing of a REAL bot) are the dialog of the canvas, with the same names.
 * Gone (Q4): the line of the mode, the columns Volume 24 h, Idade and Risco and the cards Resultado (the P&L of the bot
 * and the lines of a REAL bot), "Limites e uso" and Atividade (orders, refusals and decisions).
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
  // The single read of the orders of the bot (limit 1): one per load of the bot and after each command.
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
          setBotPnl({ market, load: line ? { kind: 'ready', block: line } : { kind: 'none' } });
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
        // The REAL bot has no simulated positions (no getPnl, BR4.4).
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
          <CanvasCard>
            <p role="status" aria-busy="true" className="my-0 text-sm" data-testid="bot-loading">
              {text.loading}
            </p>
          </CanvasCard>
        )}
        {/* 261121-paper-real-unico U3 (BR8.2, AC3.10.3): only the sentence and the way back, no data at all.
            261201-bot-delete-discovery U2 (M11, BR7.4): the same screen for a deleted bot. */}
        {load.kind === 'not-found' && <BotNotFound />}
        {load.kind === 'error' && (
          <CanvasNotice role="alert" variant="warning" data-testid="bot-error">
            <p>{text.error}</p>
            <CanvasButton
              type="button"
              variant="secondary"
              size="sm"
              className="mt-2"
              data-testid="bot-retry"
              onClick={() => void fetchBot()}
            >
              {botMessages.retry}
            </CanvasButton>
          </CanvasNotice>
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
  // 261121-paper-real-unico U3 (BR9.3): the badge of the mode next to the name.
  const badge = real ? (
    <RealBadge testId="bot-mode-badge" />
  ) : (
    <SimulatedBadge testId="bot-mode-badge" />
  );
  const kind = kindOf(bot.tokenSelection);
  const kindLabel = botMessages.discovery.kinds[kind] ?? kind;
  const emptyDraft =
    state === 'DRAFT' &&
    (bot.tokenSelection.tokens ?? []).length === 0 &&
    (bot.tokenSelection.rules ?? []).length === 0;
  const pnlCard = pnlCardOf(botPnl);
  return (
    <BotsShell title={bot.name} testId="bot" tag={badge}>
      {/* The section "Estado do bot" of the board: the badge, the line of the selection and the actions at the end. */}
      <CanvasCard
        as="section"
        aria-label={botMessages.detailCanvas.stateSection}
        data-testid="bot-header"
        className="flex-row flex-wrap items-center gap-4"
      >
        <p className="my-0 leading-8 [overflow-wrap:anywhere]">
          <BotStateBadge state={state} testId="bot-state" className="align-middle" />
          {reasons.length > 0 && (
            <span data-testid="bot-reasons" className="ml-2 text-text-secondary">
              {reasonsText(reasons).join('; ')}
            </span>
          )}
          {restart && (
            <span data-testid="bot-restart" className="ml-2 text-muted-foreground">
              ({restart})
            </span>
          )}
        </p>
        <p className="my-0 text-text-secondary" data-testid="bot-selection-line">
          {emptyDraft
            ? kindLabel
            : botMessages.detailCanvas.selectionLine(
                kindLabel,
                botMessages.detailCanvas.cycleEvery,
              )}
        </p>
        <div data-testid="bot-controls" className="flex flex-wrap items-center gap-2.5 md:ml-auto">
          {state === 'VALIDATED' && (
            <Link
              href={`/bots/new/${bot.botId}`}
              data-testid="bot-open-wizard"
              className={canvasButtonVariants({ variant: 'secondary' })}
            >
              {botMessages.resumeDraft}
            </Link>
          )}
          {commands.map((command) => (
            <CanvasButton
              key={command}
              ref={command === 'stop' ? stopButton : undefined}
              type="button"
              variant="secondary"
              disabled={busy}
              data-testid={`bot-${command}`}
              onClick={() => (command === 'stop' ? setDialog('stop') : void run(command))}
            >
              {busy ? text.working : commandLabel(command)}
            </CanvasButton>
          ))}
          {limitsEditable && (
            <CanvasButton
              ref={limitsButton}
              type="button"
              variant="secondary"
              disabled={busy}
              data-testid="bot-edit-limits"
              onClick={() => setDialog('limits')}
            >
              {text.editLimits}
            </CanvasButton>
          )}
          <EditSelectionButton
            ref={selectionButton}
            state={state}
            busy={busy}
            onOpen={() => setDialog('selection')}
          />
          <CanvasButton
            ref={deleteButton}
            type="button"
            variant="quiet"
            className="text-destructive hover:text-destructive"
            disabled={busy}
            data-testid="bot-delete"
            onClick={() => setDialog('delete')}
          >
            {deletionMessages.action}
          </CanvasButton>
        </div>
        {notice && (
          <CanvasNotice
            role="alert"
            variant="warning"
            className="basis-full"
            data-testid="bot-notice"
          >
            <p>{notice}</p>
          </CanvasNotice>
        )}
        {state === 'PAUSED' && positions.kind === 'ready' && positions.value.length > 0 && (
          <CanvasNotice variant="warning" className="basis-full" data-testid="bot-paused-positions">
            <p>{text.pausedPositions}</p>
          </CanvasNotice>
        )}
      </CanvasCard>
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
      {/* "Filtros em uso" (300 px) beside "Tokens do último ciclo" (the rest) from 1280 px, one below the other below.
          min-w-0: the row is an item of the grid of the screen, whose min-content holds the 480 px table of the last
          cycle; without it the column grew past 360 px and the page scrolled 180 px sideways (CI run 50144059345). The
          table scrolls inside its own TableScroll region instead. */}
      <div className="flex min-w-0 flex-wrap items-start gap-5" data-testid="bot-detail-cards-row">
        <CanvasCard
          as="section"
          aria-labelledby="bot-filters-title"
          data-testid="bot-filters-card"
          className="flex-[1_1_300px] gap-3"
        >
          <h2 id="bot-filters-title" className={canvasCardTitleClasses}>
            {botMessages.detailCanvas.filtersInUse}
          </h2>
          <BotFilterPanel bot={bot} filter={filter.load} onRetry={filter.retry} />
        </CanvasCard>
        {state !== 'DRAFT' && (
          <LastCycleTokens
            key={`cycle-${revision}`}
            botId={botId}
            timeZone={zone}
            discovery={kind === 'DISCOVERY'}
            className="flex-[999_1_480px]"
          />
        )}
      </div>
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
      <p className="my-0 text-text-secondary">{dialogText.intro}</p>
      {positions.length === 0 ? (
        <p className="my-0" data-testid="bot-stop-no-positions">
          {dialogText.noPositions}
        </p>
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
      <CanvasDialogFooter>
        <CanvasButton
          type="button"
          variant="secondary"
          data-testid="bot-stop-cancel"
          onClick={onCancel}
        >
          {dialogText.cancel}
        </CanvasButton>
        <CanvasButton
          type="button"
          variant="money"
          data-testid="bot-stop-confirm"
          onClick={onConfirm}
        >
          {dialogText.confirm}
        </CanvasButton>
      </CanvasDialogFooter>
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
      <p className="my-0 text-text-secondary">{dialogText.intro}</p>
      {notice && (
        <CanvasNotice role="alert" variant="warning" data-testid="bot-limits-notice">
          <p>{notice}</p>
        </CanvasNotice>
      )}
      <LimitFields
        form={form}
        errors={errors}
        testId="bot-limits-form"
        onChange={(field, value) => setForm({ ...form, [field]: value })}
      />
      <CanvasDialogFooter>
        <CanvasButton
          type="button"
          variant="secondary"
          data-testid="bot-limits-cancel"
          onClick={onCancel}
        >
          {dialogText.cancel}
        </CanvasButton>
        <CanvasButton
          type="button"
          variant="primary"
          disabled={saving}
          data-testid="bot-limits-save"
          onClick={() => void save()}
        >
          {saving ? botMessages.wizard.saving : dialogText.confirm}
        </CanvasButton>
      </CanvasDialogFooter>
    </Dialog>
  );
}
