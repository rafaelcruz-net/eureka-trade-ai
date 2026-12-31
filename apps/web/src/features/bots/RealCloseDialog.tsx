'use client';

import { useEffect, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { CloseRequest, CloseRequestPreview } from '@/lib/api/guest-api';
import { TableScroll } from '@/components/TableScroll';
import { dialogActionsClasses, noticeClasses } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { Dialog } from '@/features/bots/Dialog';
import { closeMessages as text } from '@/features/bots/close-messages';
import { formatBaseUnitsText } from '@/features/real/money';

/** 261206-frontend-redesign U2 (BR2.5): a mint address in the mono font, breaking anywhere at 360 px. */
const MINT_CELL = 'font-mono text-xs break-all';

/** What the dialog is showing: the request not made yet, the request on its way, or the request followed. */
type Phase =
  | { kind: 'intro'; error?: string }
  | { kind: 'requesting' }
  | { kind: 'tracking'; request: CloseRequest; readError?: boolean };

/** The positions of the bot before the request (F6 item 1): being read, read, or not read with the text why. */
type Preview =
  | { kind: 'loading' }
  | { kind: 'ready'; positions: CloseRequestPreview['positions'] }
  | { kind: 'failed'; error: string };

/**
 * 261201-bot-delete-discovery U4, M6 REAL (functional-spec.md F6; rules.md BR5.2, BR1.10; AC2.3.3): the closing of the
 * REAL positions of a stopped bot.
 *
 * - an open request of the bot (`openRequestId`, read by the server with the bot, so it survives a reload; or the
 *   request named by a 409 CLOSE_REQUEST_ALREADY_OPEN) is followed at once ("Ver encerramento");
 * - before the request: each token with the quantity of the bot available now (the preview of the server, the same
 *   read as the request), what the closing does and the warning that the sales leave the bot wallet and the SOL stays
 *   there, with "Encerrar posições" (ONE key per click);
 * - after: one line per token with its situation in text ("Vendendo", "Vendida", "Sem rota de venda", "Falhou") and the
 *   reason translated; the request is read again every `pollMs` while it is OPEN, and the reading stops when it ends;
 * - PARTIALLY_FAILED offers "Tentar de novo" (a new request, with a new key, only with what is left); COMPLETED offers
 *   "Excluir bot" (261229-cadastro-usuario U5: without `onDeleteBot` nothing speaks of deleting the bot); REAL_DISABLED
 *   points to the withdrawal;
 * - at 360 px the table scrolls inside its own region, never the page.
 */
export function RealCloseDialog({
  botId,
  openRequestId = null,
  returnFocusTo,
  onClose,
  onDeleteBot,
  newKey = () => crypto.randomUUID(),
  pollMs = 3000,
}: {
  botId: string;
  /** The open close request of the bot, as the server read it with the bot (`openCloseRequestId`). */
  openRequestId?: string | null;
  returnFocusTo?: HTMLElement | null;
  onClose: () => void;
  onDeleteBot?: () => void;
  newKey?: () => string;
  pollMs?: number;
}) {
  const api = useApi();
  const [phase, setPhase] = useState<Phase>({ kind: 'intro' });
  const [requestId, setRequestId] = useState<string | null>(openRequestId);
  // The request to read once before tracking it: the open one of the bot, or the one named by a 409.
  const [pending, setPending] = useState<string | null>(openRequestId);
  const [preview, setPreview] = useState<Preview | null>(null);
  const open = phase.kind === 'tracking' && phase.request.status === 'OPEN';

  // "Ver encerramento": an open request of the bot is read at once and then followed.
  useEffect(() => {
    if (pending === null) {
      return;
    }
    let cancelled = false;
    api
      .getPositionCloseRequest(botId, pending)
      .then((request) => {
        if (!cancelled) {
          setRequestId(request.requestId);
          setPhase({ kind: 'tracking', request });
        }
      })
      .catch(() => {
        if (!cancelled) {
          // The request is gone (or not readable now): back to the positions of the bot.
          setRequestId(null);
        }
      })
      .finally(() => {
        if (!cancelled) {
          setPending(null);
        }
      });
    return () => {
      cancelled = true;
    };
  }, [api, botId, pending]);

  // F6 item 1, BR5.2: without a request to follow, each token of the bot with its available quantity, read once.
  useEffect(() => {
    if (pending !== null || requestId !== null) {
      return;
    }
    const controller = new AbortController();
    setPreview({ kind: 'loading' });
    api
      .previewPositionClose(botId, { signal: controller.signal })
      .then((read) => {
        if (!controller.signal.aborted) {
          setPreview({ kind: 'ready', positions: read.positions });
        }
      })
      .catch((failure: unknown) => {
        if (!controller.signal.aborted) {
          setPreview({ kind: 'failed', error: refusalText(failure) });
        }
      });
    return () => controller.abort();
  }, [api, botId, pending, requestId]);

  // BR5.2: while the request is OPEN it is read again; the reading stops when it ends (or the dialog closes).
  useEffect(() => {
    if (!open || requestId === null) {
      return;
    }
    const controller = new AbortController();
    const timer = setTimeout(() => {
      api
        .getPositionCloseRequest(botId, requestId, { signal: controller.signal })
        .then((request) => setPhase({ kind: 'tracking', request }))
        .catch(() => {
          if (controller.signal.aborted) {
            return;
          }
          // A failed read keeps the last situation on screen; the next round tries again.
          setPhase((current) =>
            current.kind === 'tracking' ? { ...current, readError: true } : current,
          );
        });
    }, pollMs);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [api, botId, requestId, open, pollMs, phase]);

  async function request() {
    setPhase({ kind: 'requesting' });
    try {
      const created = await api.requestPositionClose(botId, newKey());
      setRequestId(created.requestId);
      setPhase({ kind: 'tracking', request: created });
    } catch (failure) {
      if (
        failure instanceof ApiError &&
        failure.code === 'CLOSE_REQUEST_ALREADY_OPEN' &&
        failure.closeRequestId
      ) {
        // The bot already has an open request (another tab, or before a reload): follow it.
        setPhase({ kind: 'intro' });
        setPending(failure.closeRequestId);
        return;
      }
      setPhase({ kind: 'intro', error: refusalText(failure) });
    }
  }

  const requesting = phase.kind === 'requesting';
  return (
    <Dialog
      title={text.title}
      testId="real-close-dialog"
      onClose={() => {
        if (!requesting) {
          onClose();
        }
      }}
      returnFocusTo={returnFocusTo}
    >
      {phase.kind !== 'tracking' && (
        <>
          <p data-testid="real-close-intro">{text.intro}</p>
          {pending === null && <PreviewList preview={preview} />}
          <p className={noticeClasses('warning')} data-testid="real-close-warning">
            {text.warning}
          </p>
        </>
      )}
      {phase.kind === 'intro' && phase.error && (
        <p role="alert" className={noticeClasses('destructive')} data-testid="real-close-error">
          {phase.error}
        </p>
      )}
      {phase.kind === 'tracking' && (
        <Tracking
          request={phase.request}
          readError={phase.readError}
          deletable={onDeleteBot !== undefined}
        />
      )}
      <div className={dialogActionsClasses}>
        <button
          type="button"
          className={buttonVariants({ variant: 'outline' })}
          data-testid="real-close-close"
          disabled={requesting}
          onClick={onClose}
        >
          {text.close}
        </button>
        {phase.kind !== 'tracking' && (
          <button
            type="button"
            className={buttonVariants()}
            data-testid="real-close-request"
            disabled={requesting || pending !== null}
            aria-busy={requesting}
            onClick={() => void request()}
          >
            {requesting ? text.requesting : text.request}
          </button>
        )}
        {phase.kind === 'tracking' && phase.request.status === 'PARTIALLY_FAILED' && (
          <button
            type="button"
            className={buttonVariants()}
            data-testid="real-close-retry"
            onClick={() => void request()}
          >
            {text.retry}
          </button>
        )}
        {phase.kind === 'tracking' && phase.request.status === 'COMPLETED' && onDeleteBot && (
          <button
            type="button"
            className={buttonVariants({ variant: 'destructive' })}
            data-testid="real-close-delete"
            onClick={onDeleteBot}
          >
            {text.deleteBot}
          </button>
        )}
      </div>
    </Dialog>
  );
}

/**
 * F6 item 1, BR5.2: each token of the bot with the quantity of the bot available now, before the request; a position
 * being sold shows "em venda". A failed read shows its text, and "Encerrar posições" still tries (it reads again).
 */
function PreviewList({ preview }: { preview: Preview | null }) {
  if (preview === null || preview.kind === 'loading') {
    return (
      <p role="status" data-testid="real-close-preview-loading">
        {text.previewLoading}
      </p>
    );
  }
  if (preview.kind === 'failed') {
    return (
      <p className={noticeClasses('destructive')} data-testid="real-close-preview-error">
        {preview.error}
      </p>
    );
  }
  if (preview.positions.length === 0) {
    return <p data-testid="real-close-preview-empty">{text.noOpenPositions}</p>;
  }
  return (
    <>
      <p>{text.previewIntro}</p>
      <TableScroll label={text.previewLabel} testId="real-close-preview">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead scope="col">{text.columns.token}</TableHead>
              <TableHead scope="col">{text.columns.quantity}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {preview.positions.map((position) => (
              <TableRow key={position.mint} data-testid="real-close-preview-position">
                <TableCell className={MINT_CELL}>{position.mint}</TableCell>
                <TableCell data-testid="real-close-preview-quantity">
                  {position.availableBaseUnits === '0'
                    ? text.previewInSale
                    : formatBaseUnitsText(position.availableBaseUnits)}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableScroll>
    </>
  );
}

function Tracking({
  request,
  readError,
  deletable,
}: {
  request: CloseRequest;
  readError?: boolean;
  deletable: boolean;
}) {
  const disabled = request.positions.some((position) => position.failureReason === 'REAL_DISABLED');
  return (
    <>
      <p role="status" data-testid="real-close-status">
        {request.status === 'COMPLETED' && !deletable
          ? text.completedKeepingBot
          : (text.requestStatuses[request.status] ?? request.status)}
      </p>
      {disabled && (
        <p className={noticeClasses('warning')} data-testid="real-close-real-disabled">
          {text.realDisabled}
        </p>
      )}
      {readError && (
        <p className={noticeClasses('destructive')} data-testid="real-close-read-error">
          {text.readFailed}
        </p>
      )}
      <TableScroll label={text.tableLabel} testId="real-close-table">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead scope="col">{text.columns.token}</TableHead>
              <TableHead scope="col">{text.columns.quantity}</TableHead>
              <TableHead scope="col">{text.columns.situation}</TableHead>
              <TableHead scope="col">{text.columns.reason}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {request.positions.map((position) => (
              <TableRow key={position.mint} data-testid="real-close-position">
                <TableCell className={MINT_CELL}>{position.mint}</TableCell>
                <TableCell data-testid="real-close-position-quantity">
                  {formatBaseUnitsText(position.plannedBaseUnits)}
                </TableCell>
                <TableCell data-testid="real-close-position-status">
                  {text.statuses[position.status] ?? position.status}
                </TableCell>
                <TableCell data-testid="real-close-position-reason">
                  {reasonText(position)}
                </TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableScroll>
    </>
  );
}

/** BR5.2: the reason in text; a closed position has none, and a reason the screen does not know gets a generic text. */
function reasonText(position: CloseRequest['positions'][number]): string {
  if (!position.failureReason || position.status === 'CLOSED') {
    return '—';
  }
  return text.reasons[position.failureReason] ?? text.otherReason;
}

/** The text of a refused request (C4); the key of the next click is always new. */
function refusalText(failure: unknown): string {
  if (!(failure instanceof ApiError)) {
    return text.failed;
  }
  switch (failure.code) {
    case 'REAL_DISABLED':
      return text.realDisabled;
    case 'CLOSE_REQUEST_ALREADY_OPEN':
      return text.alreadyOpen;
    case 'ORDER_IN_PROGRESS':
      return text.orderInProgress;
    case 'NO_OPEN_POSITIONS':
      return text.noOpenPositions;
    case 'BOT_STATE_FORBIDS_CLOSE':
      return text.notStopped;
    case 'POSITIONS_UNAVAILABLE':
      return text.positionsUnavailable;
    default:
      return text.failed;
  }
}
