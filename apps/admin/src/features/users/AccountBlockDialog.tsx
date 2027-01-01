'use client';

import { useEffect, useRef, useState, type ReactNode } from 'react';
import { Dialog } from '@/components/Dialog';
import {
  dialogActionsClasses,
  fieldClasses,
  fieldErrorText,
  formClasses,
  mutedText,
  noticeClasses,
  textareaClasses,
} from '@/components/screen-classes';
import { AlertDialog, AlertDialogContent, AlertDialogTitle } from '@/components/ui/alert-dialog';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { useApi } from '@/lib/api/ApiProvider';
import { ApiError } from '@/lib/api/client';
import { messages } from '@/lib/i18n/messages';
import { reasonProblem } from '@/features/users/correction';

const text = messages.users.block;
const errors = messages.users.dialog.errors;
const EFFECT = 'block-effect';

export type BlockAction = 'block' | 'unblock';

/**
 * "Bloquear conta" and "Desbloquear conta" (261229-cadastro-usuario U7; US6.1; BR6.2, BR7.2; board 16): what happens, a
 * reason of 1 to 500 characters and the confirmation. The focus starts in the reason and Esc cancels. The same reason
 * keeps the same Idempotency-Key. What was typed lives only in this component, so it goes away when the dialog closes.
 */
export function AccountBlockDialog({
  action,
  userId,
  person,
  onClose,
  onDone,
  onGone,
  onFailure,
  returnFocusTo,
}: {
  action: BlockAction;
  userId: string;
  /** The name, or the start and the end of the wallet. */
  person: string;
  onClose: () => void;
  onDone: () => void;
  onGone: () => void;
  onFailure: (failure: unknown) => boolean;
  returnFocusTo?: HTMLElement | null;
}) {
  const api = useApi();
  const [reason, setReason] = useState('');
  const [wrong, setWrong] = useState<string | null>(null);
  const [failed, setFailed] = useState<'failed' | 'administrator' | null>(null);
  const [sending, setSending] = useState(false);
  const [focus, setFocus] = useState<'reason' | 'save' | null>(null);
  const field = useRef<HTMLTextAreaElement>(null);
  const save = useRef<HTMLButtonElement>(null);
  const running = useRef(false);
  const attempt = useRef<{ reason: string; key: string } | null>(null);
  const copy = text[action];

  // After the commit, so the control is enabled again.
  useEffect(() => {
    if (focus !== null && !sending) {
      (focus === 'reason' ? field : save).current?.focus();
      setFocus(null);
    }
  }, [focus, sending]);

  function refuse(problem: string) {
    setWrong(problem);
    setFocus('reason');
  }

  async function confirm() {
    if (running.current) {
      return;
    }
    setFailed(null);
    const problem = reasonProblem(reason);
    if (problem !== null) {
      refuse(problem);
      return;
    }
    running.current = true;
    setSending(true);
    setWrong(null);
    const content = reason.trim();
    if (attempt.current?.reason !== content) {
      attempt.current = { reason: content, key: api.newKey() };
    }
    try {
      await api[action === 'block' ? 'blockUser' : 'unblockUser'](
        userId,
        content,
        attempt.current.key,
      );
      onDone();
    } catch (failure) {
      if (!onFailure(failure)) {
        refused(failure);
      }
    } finally {
      running.current = false;
      setSending(false);
    }
  }

  function refused(failure: unknown) {
    const error = failure instanceof ApiError ? failure : null;
    if (error?.status === 404) {
      onGone();
    } else if (
      error?.code === 'VALIDATION_FAILED' &&
      error.fields.some((refusal) => refusal.field === 'reason')
    ) {
      refuse(errors.reasonRefused);
    } else {
      setFailed(error?.code === 'ADMIN_ACCOUNT_NOT_BLOCKABLE' ? 'administrator' : 'failed');
      setFocus('save');
    }
  }

  function close() {
    if (!running.current) {
      onClose();
    }
  }

  const describedBy = [copy.reasonHelp && 'block-reason-help', wrong && 'block-reason-error']
    .filter(Boolean)
    .join(' ');
  const form = (
    <div className={formClasses}>
      <p id={EFFECT} className={mutedText} data-testid="block-effect">
        {copy.effect}
      </p>
      <div className={fieldClasses}>
        <Label htmlFor="block-reason">{text.reason}</Label>
        {copy.reasonHelp ? (
          <p id="block-reason-help" className={mutedText}>
            {copy.reasonHelp}
          </p>
        ) : null}
        <textarea
          ref={field}
          id="block-reason"
          data-testid="block-reason"
          className={textareaClasses}
          value={reason}
          disabled={sending}
          autoComplete="off"
          aria-describedby={describedBy || undefined}
          aria-invalid={wrong ? true : undefined}
          onChange={(event) => {
            setReason(event.target.value);
            setWrong(null);
          }}
        />
        {wrong ? (
          <p
            id="block-reason-error"
            role="alert"
            className={fieldErrorText}
            data-testid="block-reason-error"
          >
            {wrong}
          </p>
        ) : null}
      </div>
      {failed ? (
        <div role="alert" className={noticeClasses('destructive')} data-testid="block-failed">
          {failed === 'administrator' ? (
            <p>{text.administrator}</p>
          ) : (
            <>
              <p>
                <strong>{messages.users.dialog.failedTitle}</strong>
              </p>
              <p>{messages.users.dialog.failedHelp}</p>
            </>
          )}
        </div>
      ) : null}
      <div className={dialogActionsClasses}>
        <Button
          type="button"
          variant="outline"
          disabled={sending}
          data-testid="block-cancel"
          onClick={close}
        >
          {messages.users.dialog.cancel}
        </Button>
        <Button
          ref={save}
          type="button"
          variant={action === 'block' ? 'destructive' : 'default'}
          disabled={sending}
          data-testid="block-confirm"
          onClick={() => void confirm()}
        >
          {sending ? messages.users.dialog.saving : copy.confirm}
        </Button>
      </div>
    </div>
  );

  return action === 'block' ? (
    <Alert title={copy.title(person)} onClose={close} returnFocusTo={returnFocusTo}>
      {form}
    </Alert>
  ) : (
    <Dialog
      title={copy.title(person)}
      testId="block-dialog"
      onClose={close}
      returnFocusTo={returnFocusTo}
      describedBy={EFFECT}
    >
      {form}
    </Dialog>
  );
}

/** The Dialog of the screens with the role `alertdialog`, for what takes something away from a person. */
function Alert({
  title,
  onClose,
  returnFocusTo,
  children,
}: {
  title: string;
  onClose: () => void;
  returnFocusTo?: HTMLElement | null;
  children: ReactNode;
}) {
  useEffect(() => {
    const origin = returnFocusTo;
    return () => origin?.focus();
  }, [returnFocusTo]);

  return (
    <AlertDialog open>
      <AlertDialogContent
        portal={false}
        aria-modal="true"
        aria-describedby={EFFECT}
        data-testid="block-dialog"
        onOpenAutoFocus={(event) => {
          event.preventDefault();
          (event.currentTarget as HTMLElement | null)?.querySelector('textarea')?.focus();
        }}
        // The focus already went back on unmount (above).
        onCloseAutoFocus={(event) => event.preventDefault()}
        onEscapeKeyDown={(event) => {
          event.preventDefault();
          onClose();
        }}
      >
        <AlertDialogTitle>{title}</AlertDialogTitle>
        {children}
      </AlertDialogContent>
    </AlertDialog>
  );
}
