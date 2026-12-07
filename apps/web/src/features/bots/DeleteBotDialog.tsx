'use client';

import { useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { DeletionKind, DeletionResult } from '@/lib/api/guest-api';
import { dialogActionsClasses, mutedText, noticeClasses } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { Dialog } from '@/features/bots/Dialog';
import { deletionMessages as text } from '@/features/bots/deletion-messages';
import { rememberDeleted, wasDeleted } from '@/features/bots/deletion-state';

/** What the dialog needs of a bot: the list row or the screen of the bot give it. */
export type DeletableBot = {
  botId: string;
  name: string;
  market: string;
  state: string;
  deletionKind?: DeletionKind;
};

/** Why the deletion cannot happen now: from the kind of the read, or from a 409 of the server. */
type Refusal = { reason: string; state: string; openPositions: number };

type Phase =
  | { kind: 'confirm'; error?: string }
  | { kind: 'deleting' }
  | { kind: 'refused'; refusal: Refusal };

/**
 * 261201-bot-delete-discovery U2, M5 (BR7.1, BR7.3; interaction-spec.md C5): the dialog of the deletion of a bot. The
 * variant comes from what the server said: `HARD_DELETE` is "Apagar o rascunho" (no undo), `MARK` is "Excluir" with
 * the name, the mode and what happens to the history, `REFUSED` (or a 409 refusal of the server) is "Ainda não dá para
 * excluir" with the state and the way out (stop the bot, wait for the automatic closing, or the notice of the REAL).
 *
 * - the focus starts on "Cancelar"; Esc closes, except while "Excluindo…";
 * - ONE Idempotency-Key per opening, kept on "Tentar de novo", so a repeated attempt never deletes twice;
 * - a 409 BOT_CONFLICT says the bot changed; a 404 right after a success of this tab is "já excluído" (BR7.3).
 */
export function DeleteBotDialog({
  bot,
  returnFocusTo,
  onClose,
  onDeleted,
  onStop,
  onClosePositions,
  newKey = () => crypto.randomUUID(),
}: {
  bot: DeletableBot;
  returnFocusTo?: HTMLElement | null;
  onClose: () => void;
  onDeleted: (result: DeletionResult, message?: string) => void;
  onStop?: () => void;
  /** 261201-bot-delete-discovery U4 (F5, BR5.1): opens the closing of the REAL positions (M6 REAL). */
  onClosePositions?: () => void;
  newKey?: () => string;
}) {
  const api = useApi();
  const [key] = useState(newKey);
  const [phase, setPhase] = useState<Phase>(() => initialPhase(bot));
  const hardDelete = bot.deletionKind === 'HARD_DELETE';

  async function confirm() {
    setPhase({ kind: 'deleting' });
    try {
      const result = await api.deleteBot(bot.botId, key);
      rememberDeleted(bot.botId);
      onDeleted(result);
    } catch (failure) {
      if (!(failure instanceof ApiError)) {
        setPhase({ kind: 'confirm', error: text.failed });
        return;
      }
      if (failure.status === 404 && wasDeleted(bot.botId)) {
        onDeleted({ outcome: 'HARD_DELETED', undoDeadline: null }, text.alreadyDeleted);
        return;
      }
      if (
        failure.code === 'BOT_DELETE_NOT_ALLOWED' ||
        failure.code === 'REAL_DELETE_NOT_AVAILABLE'
      ) {
        setPhase({
          kind: 'refused',
          refusal: {
            reason:
              failure.reason ??
              (failure.code === 'REAL_DELETE_NOT_AVAILABLE' ? 'REAL_NOT_AVAILABLE' : ''),
            state: failure.deletion?.state ?? bot.state,
            openPositions: failure.deletion?.openPositions ?? 0,
          },
        });
        return;
      }
      setPhase({
        kind: 'confirm',
        error:
          failure.code === 'BOT_CONFLICT'
            ? text.conflict
            : failure.code === 'POSITIONS_UNAVAILABLE'
              ? text.positionsUnavailable
              : failure.status === 404
                ? text.notFound
                : text.failed,
      });
    }
  }

  function close() {
    if (phase.kind !== 'deleting') {
      onClose();
    }
  }

  if (phase.kind === 'refused') {
    return (
      <Dialog
        title={text.refused.title}
        testId="bot-delete-dialog"
        onClose={close}
        returnFocusTo={returnFocusTo}
      >
        <p data-testid="bot-delete-refused">{refusalText(bot, phase.refusal)}</p>
        <div className={dialogActionsClasses}>
          <button
            type="button"
            className={buttonVariants({ variant: 'outline' })}
            data-testid="bot-delete-close"
            onClick={onClose}
          >
            {text.close}
          </button>
          {onStop && canStop(phase.refusal) && (
            <button
              type="button"
              className={buttonVariants()}
              data-testid="bot-delete-stop"
              onClick={onStop}
            >
              {text.refused.stop}
            </button>
          )}
          {onClosePositions && closeAction(bot, phase.refusal) && (
            <button
              type="button"
              className={buttonVariants()}
              data-testid="bot-delete-close-positions"
              onClick={onClosePositions}
            >
              {closeAction(bot, phase.refusal)}
            </button>
          )}
        </div>
      </Dialog>
    );
  }

  const deleting = phase.kind === 'deleting';
  const error = phase.kind === 'confirm' ? phase.error : undefined;
  return (
    <Dialog
      title={hardDelete ? text.hardDelete.title : text.mark.title}
      testId="bot-delete-dialog"
      onClose={close}
      returnFocusTo={returnFocusTo}
    >
      {hardDelete ? (
        <p data-testid="bot-delete-body">{text.hardDelete.body(bot.name)}</p>
      ) : (
        <>
          <p data-testid="bot-delete-body">
            {text.mark.body(bot.name, text.modes[bot.market] ?? bot.market)}
          </p>
          <p className={mutedText}>{text.mark.undoHint}</p>
        </>
      )}
      {error && (
        <p role="alert" className={noticeClasses('destructive')} data-testid="bot-delete-error">
          {error}
        </p>
      )}
      <div className={dialogActionsClasses}>
        <button
          type="button"
          className={buttonVariants({ variant: 'outline' })}
          data-testid="bot-delete-cancel"
          disabled={deleting}
          onClick={onClose}
        >
          {text.cancel}
        </button>
        <button
          type="button"
          className={buttonVariants({ variant: 'destructive' })}
          data-testid="bot-delete-confirm"
          disabled={deleting}
          aria-busy={deleting}
          onClick={() => void confirm()}
        >
          {deleting
            ? text.deleting
            : error
              ? text.retry
              : hardDelete
                ? text.hardDelete.confirm
                : text.mark.confirm}
        </button>
      </div>
    </Dialog>
  );
}

/** BR7.1: the variant the read of the bot already tells; the server checks everything again under the lock. */
function initialPhase(bot: DeletableBot): Phase {
  if (bot.deletionKind !== 'REFUSED') {
    return { kind: 'confirm' };
  }
  // 261201-bot-delete-discovery U4 (BR4.2): a REAL bot follows the same kinds; the read says REFUSED only by state.
  return {
    kind: 'refused',
    refusal: { reason: `STATE_${bot.state}`, state: bot.state, openPositions: 0 },
  };
}

function canStop(refusal: Refusal): boolean {
  return refusal.reason === 'STATE_ACTIVE' || refusal.reason === 'STATE_PAUSED';
}

/**
 * 261201-bot-delete-discovery U4 (F5, BR5.1): the way out of a refusal of a REAL bot: "Encerrar posições" for an open
 * position, "Ver encerramento" while its positions are being sold; nothing for a PAPER bot.
 */
function closeAction(bot: DeletableBot, refusal: Refusal): string | null {
  if (bot.market !== 'REAL') {
    return null;
  }
  if (refusal.reason === 'OPEN_POSITION') {
    return text.refused.closePositions;
  }
  if (refusal.reason === 'CLOSE_PENDING') {
    return text.refused.viewClosing;
  }
  return null;
}

/** BR1.5, M5: the sentence of each refusal; a PAPER bot never offers "Encerrar posições". */
export function refusalText(bot: DeletableBot, refusal: Refusal): string {
  if (refusal.reason === 'REAL_NOT_AVAILABLE') {
    // The refusal of the U2, no longer answered since the U4; kept for an answer of an older server.
    return text.refused.real;
  }
  if (bot.market === 'REAL') {
    switch (refusal.reason) {
      case 'OPEN_POSITION':
        return text.refused.realOpenPosition;
      case 'CLOSE_PENDING':
        return text.refused.realClosePending;
      case 'ORDER_IN_PROGRESS':
        return text.refused.realOrderInProgress;
    }
  }
  switch (refusal.reason) {
    case 'STATE_CLOSING_PENDING':
      return text.refused.closing(refusal.openPositions);
    case 'OPEN_POSITION':
      return text.refused.openPositions(refusal.openPositions);
    default:
      return text.refused.active(text.states[refusal.state] ?? refusal.state);
  }
}
