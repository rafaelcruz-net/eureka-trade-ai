'use client';

import { forwardRef, useEffect, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { BotDetail, BotState, BotTokenSelection } from '@/lib/api/guest-api';
import { useSession } from '@/features/auth/SessionProvider';
import { dialogActionsClasses, mutedText, noticeClasses } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { Dialog } from '@/features/bots/Dialog';
import { fieldErrorsOf, isUnauthenticated } from '@/features/bots/errors';
import { botMessages } from '@/features/bots/messages';
import {
  blockedReason,
  kindOf,
  SelectionStep,
  selectionReady,
  type KindedSelection,
} from '@/features/bots/SelectionStep';
import { useDefaultFilter } from '@/features/bots/useDefaultFilter';
import { validateSelection, type FieldErrors } from '@/features/bots/validation';
import {
  acceptanceReasonId,
  isAcceptanceRequired,
  RealDiscoveryAcceptance,
  realDiscoveryAsked,
} from '@/features/bots/RealDiscoveryAcceptance';

const text = botMessages.discovery;

/** BR4.3: outside the draft, the selection is edited only in VALIDATED, PAUSED or STOPPED. */
export function selectionEditable(state: BotState): boolean {
  return state === 'VALIDATED' || state === 'PAUSED' || state === 'STOPPED';
}

/**
 * "Editar seleção" on the bot screen (261201-bot-delete-discovery U1; US1.4; BR4.3): absent for a draft (the wizard
 * edits it); disabled for ACTIVE and CLOSING_PENDING with the visible reason "Pause o bot para editar a seleção.".
 */
export const EditSelectionButton = forwardRef<
  HTMLButtonElement,
  { state: BotState; busy: boolean; onOpen: () => void }
>(function EditSelectionButton({ state, busy, onOpen }, ref) {
  if (state === 'DRAFT') {
    return null;
  }
  const editable = selectionEditable(state);
  return (
    <span className="inline-flex flex-wrap items-center gap-2">
      <button
        ref={ref}
        type="button"
        // 261216-web-canvas-fidelity U3 (BR3.12; D3-3): a border button of the card "Estado do bot".
        className={canvasButtonVariants({ variant: 'secondary' })}
        disabled={busy || !editable}
        aria-describedby={editable ? undefined : 'bot-edit-selection-blocked'}
        data-testid="bot-edit-selection"
        onClick={onOpen}
      >
        {text.edit}
      </button>
      {!editable && (
        <span
          id="bot-edit-selection-blocked"
          className="text-sm text-muted-foreground"
          data-testid="bot-edit-selection-blocked"
        >
          {' '}
          {text.editBlocked}
        </span>
      )}
    </span>
  );
});

/**
 * The dialog of the selection (261201-bot-delete-discovery U1; US1.4; BR4.1 to BR4.3; NFR5.10): the same three kinds
 * of the wizard; "Salvar seleção" sends `PUT /bots/{botId}/selection` with the version the screen saw. The key of ONE
 * confirmation is created when the dialog opens and reused on every new attempt, so a repeated click never writes
 * twice. A newer version on the server (409 BOT_CONFLICT) says so; nothing is written.
 */
export function EditSelectionDialog({
  bot,
  returnFocusTo,
  onCancel,
  onSaved,
}: {
  bot: BotDetail;
  returnFocusTo: HTMLElement | null;
  onCancel: () => void;
  onSaved: () => void;
}) {
  const api = useApi();
  const { expire } = useSession();
  const [selection, setSelection] = useState<KindedSelection>(() => ({
    kind: kindOf(bot.tokenSelection),
    tokens: bot.tokenSelection.tokens ?? [],
    rules: bot.tokenSelection.rules ?? [],
  }));
  const [key] = useState(() => crypto.randomUUID());
  const [errors, setErrors] = useState<FieldErrors>({});
  const [notice, setNotice] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const filter = useDefaultFilter(selection.kind === 'DISCOVERY');
  const ready = selectionReady(selection, filter.load);
  const reason = blockedReason(selection, filter.load);
  // 261201-bot-delete-discovery U3 (BR3.2 to BR3.4): a REAL bot with "Filtro padrão" asks the acceptance before
  // "Salvar", unchecked at every opening (the state of this dialog) and whenever the kind changes.
  const asksAcceptance = realDiscoveryAsked(bot.market, selection.kind);
  const [accepted, setAccepted] = useState(false);
  useEffect(() => {
    setAccepted(false);
  }, [selection.kind]);

  async function save() {
    const local = validateSelection(selection);
    if (Object.keys(local).length > 0) {
      setErrors(local);
      return;
    }
    setSaving(true);
    setErrors({});
    setNotice(null);
    try {
      const body: BotTokenSelection = asksAcceptance
        ? { ...(selection as BotTokenSelection), realDiscoveryAccepted: true }
        : (selection as BotTokenSelection);
      await api.changeBotSelection(bot.botId, body, bot.version, key);
      onSaved();
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      const fields = fieldErrorsOf(failure);
      setErrors(fields);
      if (isAcceptanceRequired(failure)) {
        setAccepted(false);
        setNotice(text.realAcceptRefused);
      } else if (Object.keys(fields).length === 0) {
        setNotice(
          failure instanceof ApiError &&
            (failure.code === 'BOT_CONFLICT' || failure.code === 'BOT_STATE_FORBIDS_EDIT')
            ? failure.code === 'BOT_CONFLICT'
              ? text.editConflict
              : text.editBlocked
            : text.editError,
        );
      }
      setSaving(false);
    }
  }

  return (
    <Dialog
      title={text.editTitle}
      testId="bot-selection-dialog"
      onClose={onCancel}
      returnFocusTo={returnFocusTo}
    >
      <p>{text.editIntro}</p>
      {notice && (
        <p role="alert" className={noticeClasses('destructive')} data-testid="bot-selection-notice">
          {notice}
        </p>
      )}
      <SelectionStep
        selection={selection}
        errors={errors}
        filter={filter.load}
        onRetryFilter={filter.retry}
        onChange={setSelection}
        idPrefix="bot-selection"
      />
      {reason && (
        <p className={mutedText} data-testid="bot-selection-reason">
          {reason}
        </p>
      )}
      {asksAcceptance && (
        <RealDiscoveryAcceptance
          idPrefix="bot-selection"
          accepted={accepted}
          onChange={setAccepted}
        />
      )}
      <div className={dialogActionsClasses}>
        <button
          type="button"
          className={buttonVariants({ variant: 'outline' })}
          data-testid="bot-selection-cancel"
          onClick={onCancel}
        >
          {text.editCancel}
        </button>
        <button
          type="button"
          className={buttonVariants()}
          disabled={saving || !ready || (asksAcceptance && !accepted)}
          aria-describedby={
            asksAcceptance && !accepted ? acceptanceReasonId('bot-selection') : undefined
          }
          data-testid="bot-selection-save"
          onClick={() => void save()}
        >
          {saving ? botMessages.wizard.saving : text.editSave}
        </button>
      </div>
    </Dialog>
  );
}
