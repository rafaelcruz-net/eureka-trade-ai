'use client';

import { useEffect, useRef, useState } from 'react';
import { Dialog } from '@/components/Dialog';
import { bodyText, dialogActionsClasses, fieldErrorText } from '@/components/screen-classes';
import { Button } from '@/components/ui/button';
import { useApi } from '@/lib/api/ApiProvider';
import type { WaitlistRequest } from '@/lib/api/admin-api';
import { visibleText } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { actionFailure } from '@/features/waitlist/action-result';

const common = messages.waitlist;
const text = messages.waitlist.deleteDialog;

/**
 * 261221-site-comercial U3 (US4.3; BR3.1, BR4.1 to BR4.3; mockup T7): "Apagar o pedido de {e-mail}?" before the call.
 * While it runs nothing closes the dialog; a failure stays in it, in text, and a new attempt repeats the same key.
 */
export function DeleteWaitlistRequestDialog({
  request,
  onClose,
  onDeleted,
  onGone,
  onFailure,
  returnFocusTo,
}: {
  request: WaitlistRequest;
  /** `uncertain`: an attempt had no answer, so the list may be outdated. */
  onClose: (uncertain: boolean) => void;
  onDeleted: () => void;
  onGone: () => void;
  onFailure: (failure: unknown) => boolean;
  returnFocusTo?: HTMLElement | null;
}) {
  const api = useApi();
  const [key] = useState(() => api.newKey());
  const [error, setError] = useState<string | null>(null);
  const [sending, setSending] = useState(false);
  const running = useRef(false);
  const uncertain = useRef(false);
  const submitButton = useRef<HTMLButtonElement>(null);

  // The disabled button loses the focus while the call runs: after a failure it comes back to it.
  useEffect(() => {
    if (!sending && error !== null && document.activeElement === document.body) {
      submitButton.current?.focus();
    }
  }, [sending, error]);

  async function confirm() {
    if (running.current) {
      return;
    }
    running.current = true;
    setSending(true);
    setError(null);
    try {
      await api.deleteWaitlistRequest(request.requestId, key);
      onDeleted();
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
    const kind = actionFailure(failure);
    if (kind === 'gone') {
      onGone();
    } else if (kind === 'uncertain' || kind === 'in-progress') {
      uncertain.current = true;
      setError(kind === 'uncertain' ? common.uncertain : common.inProgress);
    } else {
      setError(text.failed);
    }
  }

  function close() {
    if (!running.current) {
      onClose(uncertain.current);
    }
  }

  return (
    <Dialog
      title={text.title(visibleText(request.email))}
      testId="waitlist-delete-dialog"
      onClose={close}
      returnFocusTo={returnFocusTo}
    >
      <p className={bodyText}>{text.body}</p>
      {error ? (
        <p role="alert" className={fieldErrorText} data-testid="waitlist-delete-error">
          {error}
        </p>
      ) : null}
      <div className={dialogActionsClasses}>
        <Button
          type="button"
          variant="outline"
          disabled={sending}
          data-testid="waitlist-delete-cancel"
          onClick={close}
        >
          {common.cancel}
        </Button>
        <Button
          ref={submitButton}
          type="button"
          variant="destructive"
          disabled={sending}
          data-testid="waitlist-delete-confirm"
          onClick={() => void confirm()}
        >
          {sending ? text.submitting : text.submit}
        </Button>
      </div>
    </Dialog>
  );
}
