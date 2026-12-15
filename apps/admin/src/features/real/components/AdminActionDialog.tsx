'use client';

import { useEffect, useRef, useState, type ReactNode } from 'react';
import { AlertDialog, AlertDialogContent, AlertDialogTitle } from '@/components/ui/alert-dialog';
import { Button } from '@/components/ui/button';
import {
  dialogActionsClasses,
  fieldClasses,
  fieldErrorText,
  mutedText,
  noticeClasses,
  plainTextClasses,
  textareaClasses,
} from '@/components/screen-classes';
import { codePoints } from '@/lib/format';
import { cn } from '@/lib/utils';
import type { AdminActionState } from '@/features/real/hooks/useAdminAction';
import { adminRealMessages as text } from '@/features/real/messages';

export const REASON_MAX = 500;

/** U6-NFR1.11: the reason is counted in CHARACTERS (code points, as the server counts), never bytes, after trimming. */
export function reasonLength(reason: string): number {
  return codePoints(reason.trim());
}

export function reasonProblem(reason: string): string | null {
  const length = reasonLength(reason);
  if (length === 0) {
    return text.reason.empty;
  }
  return length > REASON_MAX ? text.reason.tooLong : null;
}

/**
 * 261113-trading-real-bot U6 (BR9.2, BR9.3; U6-NFR1.11, U6-NFR6.2, U6-NFR3.3): every action of the REAL section goes
 * through this dialog: the effect in text, the fields of the action, a reason of 1 to 500 characters checked before
 * sending, and the confirmation. The first focus is "Cancelar"; Esc closes without effect and the focus returns to the
 * opener. While sending, "Confirmar" is disabled; a refusal of the server is shown in text with the id for support.
 *
 * 261206-frontend-redesign U4 (BR4.9, decision Q1): the same props, title, role, texts and data-testid, with the Radix
 * AlertDialog (role="alertdialog") inside in place of the native <dialog>. The title is the accessible name; a click
 * outside never closes it; Esc while sending does nothing, as before.
 */
export function AdminActionDialog<R>({
  title,
  effect,
  testId,
  state,
  onSubmit,
  onClose,
  returnFocusTo,
  reasonRequired = true,
  ready = true,
  reasonText,
  children,
}: {
  title: string;
  effect: string;
  testId: string;
  state: AdminActionState<R>;
  onSubmit: (reason: string) => void;
  onClose: () => void;
  returnFocusTo?: HTMLElement | null;
  /** The unblock of a token has no body on the server, so it asks only the confirmation. */
  reasonRequired?: boolean;
  /** The fields of the action are valid. */
  ready?: boolean;
  /**
   * 261213-canvas-fidelity U5 (Q10 A; BR10.6; NFR15.4): the reason typed on the screen (the kill switch REAL). With it
   * the dialog has no field: it shows the trimmed reason as text, checks it again (the error shows at once and
   * "Confirmar" stays disabled) and sends exactly the trimmed reason. Without it, the dialog of today.
   */
  reasonText?: string;
  children?: ReactNode;
}) {
  const cancel = useRef<HTMLButtonElement>(null);
  const [typed, setReason] = useState('');
  const [touched, setTouched] = useState(false);
  const fromScreen = reasonText !== undefined;
  const reason = fromScreen ? reasonText : typed;
  const sending = state.kind === 'sending';
  const problem = reasonRequired ? reasonProblem(reason) : null;
  const showProblem = fromScreen ? problem : touched && problem;
  const closeRef = useRef(onClose);
  closeRef.current = onClose;
  const sendingRef = useRef(sending);
  sendingRef.current = sending;

  // The screens unmount the dialog when it closes; the focus goes back at once to the opener, as before.
  useEffect(() => {
    const origin = returnFocusTo;
    return () => origin?.focus();
  }, [returnFocusTo]);

  function close() {
    if (!sendingRef.current) {
      closeRef.current();
    }
  }

  return (
    <AlertDialog open>
      <AlertDialogContent
        portal={false}
        aria-modal="true"
        aria-describedby={`${testId}-effect`}
        data-testid={testId}
        onOpenAutoFocus={(event) => {
          event.preventDefault();
          cancel.current?.focus();
        }}
        // The focus already went back on unmount (above).
        onCloseAutoFocus={(event) => event.preventDefault()}
        onEscapeKeyDown={(event) => {
          event.preventDefault();
          close();
        }}
      >
        <AlertDialogTitle>{title}</AlertDialogTitle>
        <p id={`${testId}-effect`} className="my-0 text-sm" data-testid={`${testId}-effect`}>
          {effect}
        </p>
        {children}
        {reasonRequired && fromScreen && (
          <p className={cn(plainTextClasses, 'text-sm')} data-testid={`${testId}-reason-text`}>
            {reason.trim()}
          </p>
        )}
        {reasonRequired && !fromScreen && (
          <p className={fieldClasses}>
            <label htmlFor={`${testId}-reason`} className="text-sm font-medium">
              {text.reason.label}
            </label>
            <textarea
              id={`${testId}-reason`}
              value={reason}
              rows={3}
              className={textareaClasses}
              aria-invalid={touched && problem ? true : undefined}
              aria-describedby={`${testId}-reason-count`}
              onChange={(event) => setReason(event.target.value)}
              data-testid={`${testId}-reason`}
            />
            <span id={`${testId}-reason-count`} className={mutedText}>
              {text.reason.count(reasonLength(reason))}
            </span>
          </p>
        )}
        {showProblem && (
          <p role="alert" className={fieldErrorText} data-testid={`${testId}-reason-error`}>
            {showProblem}
          </p>
        )}
        {state.kind === 'error' && (
          <div
            role="alert"
            className={noticeClasses('destructive')}
            data-testid={`${testId}-error`}
          >
            <p>{state.error.text}</p>
            {state.error.correlationId && (
              <p className={mutedText}>{text.supportCode(state.error.correlationId)}</p>
            )}
          </div>
        )}
        <p className={dialogActionsClasses}>
          <Button
            ref={cancel}
            type="button"
            variant="outline"
            disabled={sending}
            onClick={close}
            data-testid={`${testId}-cancel`}
          >
            {text.cancel}
          </Button>{' '}
          <Button
            type="button"
            disabled={sending || !ready || (fromScreen && problem !== null)}
            onClick={() => {
              setTouched(true);
              if (!problem) {
                onSubmit(reason.trim());
              }
            }}
            data-testid={`${testId}-submit`}
          >
            {sending ? text.sending : state.kind === 'error' ? text.retry : text.confirm}
          </Button>
        </p>
      </AlertDialogContent>
    </AlertDialog>
  );
}
