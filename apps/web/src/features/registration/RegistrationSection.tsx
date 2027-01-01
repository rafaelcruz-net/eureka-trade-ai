'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { Registration } from '@/lib/api/guest-api';
import { mutedText } from '@/components/screen-classes';
import { CanvasButton, canvasTextLinkClasses } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { registrationMessages } from '@/features/registration/messages';
import { RegistrationData } from '@/features/registration/RegistrationData';
import { RegistrationEdit } from '@/features/registration/RegistrationEdit';
import { cn } from '@/lib/utils';

const text = registrationMessages.section;

type Load =
  | { kind: 'loading' }
  | { kind: 'absent' }
  | { kind: 'error' }
  | { kind: 'ready'; registration: Registration };

/**
 * 261229-cadastro-usuario U6 (US4.1, US4.2; F1, F2; BR6.1; SD-9; boards 12 ContaCadastro and 13 ContaCadastroEditar):
 * "Seu cadastro" in the account. It reads its own data, so its loading and its failure never touch the rest of the
 * screen; with the registration turned off (404) it does not exist. "Editar" puts the form in the place of the list;
 * saving or cancelling gives the focus back to the button. Nothing is stored, logged or put in the address.
 */
export function RegistrationSection({
  onSessionEnded,
  onAskCorrection,
}: {
  onSessionEnded: () => void;
  /** Takes the person to a request of correction; without it the sentence has no link. */
  onAskCorrection?: () => void;
}) {
  const api = useApi();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const [editing, setEditing] = useState(false);
  const [saved, setSaved] = useState(false);
  const edit = useRef<HTMLButtonElement>(null);
  /** Set when the form closes: the button exists only after the list is back on the screen. */
  const returnFocus = useRef(false);

  const read = useCallback(async () => {
    setLoad({ kind: 'loading' });
    try {
      setLoad({ kind: 'ready', registration: await api.getRegistration() });
    } catch (failure) {
      if (failure instanceof ApiError && failure.status === 401) {
        onSessionEnded();
        return;
      }
      setLoad(
        failure instanceof ApiError && failure.status === 404
          ? { kind: 'absent' }
          : { kind: 'error' },
      );
    }
  }, [api, onSessionEnded]);

  useEffect(() => {
    void read();
  }, [read]);

  useEffect(() => {
    if (returnFocus.current && !editing && load.kind === 'ready') {
      returnFocus.current = false;
      edit.current?.focus();
    }
  }, [editing, load]);

  function close() {
    returnFocus.current = true;
    setEditing(false);
  }

  if (load.kind === 'absent') {
    return null;
  }
  const open = editing && load.kind === 'ready';
  return (
    <CanvasCard
      as="section"
      aria-labelledby="registration-section-title"
      data-testid="registration-section"
    >
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 id="registration-section-title" className={canvasCardTitleClasses}>
          {open ? text.editTitle : text.title}
        </h2>
        {load.kind === 'ready' && !editing && (
          <CanvasButton
            ref={edit}
            type="button"
            variant="secondary"
            size="sm"
            aria-label={text.editLabel}
            data-testid="registration-edit"
            onClick={() => {
              setSaved(false);
              setEditing(true);
            }}
          >
            {text.edit}
          </CanvasButton>
        )}
      </div>
      {saved && (
        <CanvasNotice role="status" data-testid="registration-saved">
          <p className="font-semibold">{text.savedTitle}</p>
          {load.kind === 'ready' && <p>{text.savedBody}</p>}
        </CanvasNotice>
      )}
      {load.kind === 'loading' && (
        <p
          role="status"
          aria-busy="true"
          className="my-0 text-sm"
          data-testid="registration-loading"
        >
          {text.loading}
        </p>
      )}
      {load.kind === 'error' && (
        <CanvasNotice role="alert" variant="warning" data-testid="registration-error">
          <p className="font-semibold">{text.errorTitle}</p>
          <p>{text.errorBody}</p>
          <CanvasButton
            type="button"
            variant="secondary"
            size="sm"
            className="mt-2"
            data-testid="registration-retry"
            onClick={() => void read()}
          >
            {registrationMessages.retry}
          </CanvasButton>
        </CanvasNotice>
      )}
      {load.kind === 'ready' &&
        (open ? (
          <RegistrationEdit
            registration={load.registration}
            onCancel={close}
            onSaved={() => {
              setSaved(true);
              close();
              void read();
            }}
            onGone={() => setLoad({ kind: 'absent' })}
            onNewer={(registration) => setLoad({ kind: 'ready', registration })}
            onSessionEnded={onSessionEnded}
          />
        ) : (
          <>
            <RegistrationData registration={load.registration} />
            <p className={mutedText} data-testid="registration-correction">
              {text.correctionBefore}
              {onAskCorrection ? (
                <button
                  type="button"
                  className={cn(canvasTextLinkClasses, 'cursor-pointer')}
                  data-testid="registration-correction-link"
                  onClick={onAskCorrection}
                >
                  {text.correctionLink}
                </button>
              ) : (
                text.correctionLink
              )}
              {text.correctionAfter}
            </p>
          </>
        ))}
    </CanvasCard>
  );
}
