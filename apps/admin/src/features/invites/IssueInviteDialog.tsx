'use client';

import { useEffect, useRef, useState } from 'react';
import { Dialog } from '@/components/Dialog';
import {
  bodyText,
  dialogActionsClasses,
  fieldClasses,
  fieldErrorText,
  formClasses,
  mutedText,
  noticeClasses,
} from '@/components/screen-classes';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { Invite, TenantOption } from '@/lib/api/admin-api';
import { parseEmail } from '@/lib/email';
import { dateTime } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { actionFailure } from '@/features/waitlist/action-result';

const text = messages.invites;
const DEFAULT_HOURS = 7 * 24;
const MAX_HOURS = 30 * 24;

type Field = 'email' | 'tenant' | 'hours';

/** `field` is where the focus goes and which control is invalid; without it the error is of the whole form. */
interface FormError {
  field?: Field;
  message: string;
}

type Outcome =
  /** The link, shown once. */
  | { kind: 'link'; code: string }
  /** The invitation exists and its link is gone. */
  | { kind: 'lost'; invite: Invite }
  /** Another content with the key of an attempt without answer: that attempt may have issued an invitation. */
  | { kind: 'may-exist'; since: string };

/** What was sent. While nothing of it changes, a new attempt repeats exactly the same call. */
interface Attempt {
  email: string | undefined;
  tenantId: string;
  hours: number;
  expiresAt: string;
}

/**
 * Issuance of an invitation (F6; BR5.1; AC7.1.1): the tenant among the ACTIVE ones, the validity of 1 hour to 30 days
 * (default 7 days), an Idempotency-Key generated when the dialog opens. After a 201 the FULL code is shown once, with
 * "Copiar link"; afterwards only its suffix exists anywhere. Refusals of U3 (422, 409) are shown on the form.
 *
 * 261229-cadastro-usuario U2 (BR5.1, BR5.2; SD-7, RD-3; board 16): with the registration on, the e-mail of the person is
 * the first field. It lives only in the state of this dialog. If the switch changed since the list was read, the refusal
 * of the api makes the field appear or go. The instant of the validity is born with the first attempt, as in the dialog
 * of the waitlist, so repeating a call without answer never asks for a second invitation.
 */
export function IssueInviteDialog({
  guestAppOrigin,
  timeZone,
  registrationRequired,
  onClose,
  onIssued,
  onStale,
  onFailure,
  now = () => Date.now(),
  returnFocusTo,
}: {
  guestAppOrigin: string;
  timeZone: string;
  /** What the list said when the dialog opened; false also while it loads or after it failed. */
  registrationRequired: boolean;
  onClose: () => void;
  onIssued: (invite: Invite) => void;
  /** The list behind the dialog may be outdated. */
  onStale: () => void;
  onFailure: (failure: unknown) => boolean;
  now?: () => number;
  returnFocusTo?: HTMLElement | null;
}) {
  const api = useApi();
  const [key] = useState(() => api.newKey());
  const [askEmail, setAskEmail] = useState(registrationRequired);
  const [email, setEmail] = useState('');
  const [tenants, setTenants] = useState<TenantOption[] | null>(null);
  const [tenantId, setTenantId] = useState('');
  const [hours, setHours] = useState(String(DEFAULT_HOURS));
  const [error, setError] = useState<FormError | null>(null);
  const [sending, setSending] = useState(false);
  const [outcome, setOutcome] = useState<Outcome | null>(null);
  const [copied, setCopied] = useState<string | null>(null);
  const running = useRef(false);
  const attempt = useRef<Attempt | null>(null);
  const uncertainSince = useRef<string | null>(null);
  const emailInput = useRef<HTMLInputElement>(null);
  const tenantSelect = useRef<HTMLSelectElement>(null);
  const hoursInput = useRef<HTMLInputElement>(null);
  const submitButton = useRef<HTMLButtonElement>(null);
  const resultButton = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    api
      .listTenants()
      .then(setTenants)
      .catch((failure: unknown) => {
        if (!onFailure(failure)) {
          setError({ message: text.tenantsError });
        }
      });
  }, [api, onFailure]);

  // The focus goes to the field with the error. Without one, the button that was disabled during the call gets it back.
  useEffect(() => {
    if (outcome !== null) {
      resultButton.current?.focus();
    } else if (error !== null && !sending) {
      const fields = { email: emailInput, tenant: tenantSelect, hours: hoursInput };
      if (error.field) {
        fields[error.field].current?.focus();
      } else if (document.activeElement === document.body) {
        submitButton.current?.focus();
      }
    }
  }, [outcome, error, sending]);

  async function submit() {
    if (running.current) {
      return;
    }
    const address = askEmail ? parseEmail(email) : undefined;
    const validHours = /^\d{1,3}$/.test(hours) ? parseInt(hours, 10) : -1;
    if (address === null) {
      setError({ field: 'email', message: text.emailInvalid });
      return;
    }
    if (!tenantId) {
      setError({ field: 'tenant', message: text.tenantRequired });
      return;
    }
    if (validHours < 1 || validHours > MAX_HOURS) {
      setError({ field: 'hours', message: text.validityInvalid });
      return;
    }
    const startedAt = now();
    const previous = attempt.current;
    if (
      previous?.email !== address ||
      previous?.tenantId !== tenantId ||
      previous.hours !== validHours
    ) {
      attempt.current = {
        email: address,
        tenantId,
        hours: validHours,
        expiresAt: new Date(startedAt + validHours * 3_600_000).toISOString(),
      };
    }
    const { expiresAt } = attempt.current!;
    running.current = true;
    setSending(true);
    setError(null);
    try {
      const invite = await api.issueInvite(
        { ...(address === undefined ? {} : { email: address }), tenantId, expiresAt },
        key,
      );
      setOutcome(invite.code ? { kind: 'link', code: invite.code } : { kind: 'lost', invite });
      onIssued(invite);
    } catch (failure) {
      if (!onFailure(failure)) {
        refused(failure, new Date(startedAt).toISOString());
      }
    } finally {
      running.current = false;
      setSending(false);
    }
  }

  function refused(failure: unknown, startedAt: string) {
    const kind = actionFailure(failure);
    if (kind === 'refused' && uncertainSince.current === null) {
      // Nothing was issued: the validity counts from the next attempt, however late it comes.
      attempt.current = null;
    }
    if (kind === 'uncertain' || kind === 'in-progress') {
      uncertainSince.current ??= startedAt;
      setError({ message: kind === 'uncertain' ? text.uncertain : text.inProgress });
    } else if (kind === 'different-content' && uncertainSince.current !== null) {
      setOutcome({ kind: 'may-exist', since: uncertainSince.current });
      onStale();
    } else if (failure instanceof ApiError && failure.fields.some((f) => f.field === 'email')) {
      emailRefused(failure.status);
    } else {
      setError({
        message:
          failure instanceof ApiError && failure.fields.length > 0
            ? fieldsOf(failure)
            : text.issueError,
      });
    }
  }

  /** BR5.2: 400 is an e-mail sent with the registration off; 422 is one missing or invalid with it on. */
  function emailRefused(status: number) {
    const required = status !== 400;
    setError(
      required ? { field: 'email', message: text.emailInvalid } : { message: text.registrationOff },
    );
    if (required !== askEmail) {
      setAskEmail(required);
      setEmail('');
      onStale();
    }
  }

  function close() {
    if (running.current) {
      return;
    }
    if (outcome === null && uncertainSince.current !== null) {
      onStale();
    }
    onClose();
  }

  const link =
    outcome?.kind === 'link' ? `${guestAppOrigin.replace(/\/+$/, '')}/convite/${outcome.code}` : '';

  async function copy() {
    try {
      await navigator.clipboard.writeText(link);
      setCopied(text.copied);
    } catch {
      setCopied(text.copyFailed);
    }
  }

  const errorId = 'issue-invite-error';
  const invalid = (field: Field) => error?.field === field || undefined;
  const describedBy = (field: Field, help?: string) =>
    [help, invalid(field) ? errorId : undefined].filter(Boolean).join(' ') || undefined;
  const errorLine = error ? (
    <p id={errorId} role="alert" className={fieldErrorText} data-testid="issue-invite-error">
      {error.message}
    </p>
  ) : null;

  return (
    <Dialog
      title={text.issueTitle}
      testId="issue-invite-dialog"
      onClose={close}
      returnFocusTo={returnFocusTo}
    >
      {outcome?.kind === 'link' ? (
        <div className={formClasses}>
          <p role="status" className={bodyText} data-testid="issue-invite-issued">
            {text.issued}
          </p>
          <div className={fieldClasses}>
            <Label htmlFor="issue-invite-link">{text.code}</Label>
            <Input id="issue-invite-link" readOnly value={link} data-testid="issue-invite-link" />
          </div>
          <div className={dialogActionsClasses}>
            <Button
              ref={resultButton}
              type="button"
              data-testid="issue-invite-copy"
              onClick={() => void copy()}
            >
              {text.copyLink}
            </Button>
            <Button
              type="button"
              variant="outline"
              data-testid="issue-invite-close"
              onClick={close}
            >
              {text.close}
            </Button>
          </div>
          {copied ? (
            <p className={mutedText} data-testid="issue-invite-copied">
              {copied}
            </p>
          ) : null}
        </div>
      ) : null}
      {outcome?.kind === 'lost' || outcome?.kind === 'may-exist' ? (
        <div className={formClasses}>
          <div role="alert" className={noticeClasses('warning')} data-testid="issue-invite-lost">
            <p className="my-0">{outcome.kind === 'lost' ? text.lost : text.mayExist}</p>
            <p className="my-0">
              {outcome.kind === 'lost'
                ? text.lostInvite(
                    outcome.invite.codeSuffix,
                    dateTime(outcome.invite.createdAt, timeZone),
                  )
                : text.mayExistSince(dateTime(outcome.since, timeZone))}
            </p>
          </div>
          <div className={dialogActionsClasses}>
            <Button
              ref={resultButton}
              type="button"
              variant="outline"
              data-testid="issue-invite-close"
              onClick={close}
            >
              {text.close}
            </Button>
          </div>
        </div>
      ) : null}
      {outcome === null ? (
        <div className={formClasses}>
          {askEmail ? (
            <div className={fieldClasses}>
              <Label htmlFor="issue-invite-email">{text.email}</Label>
              <p id="issue-invite-email-help" className={mutedText}>
                {text.emailHelp}
              </p>
              <Input
                ref={emailInput}
                id="issue-invite-email"
                type="text"
                inputMode="email"
                autoComplete="off"
                autoCapitalize="none"
                spellCheck={false}
                placeholder={text.emailPlaceholder}
                value={email}
                disabled={sending}
                aria-invalid={invalid('email')}
                aria-describedby={describedBy('email', 'issue-invite-email-help')}
                data-testid="issue-invite-email"
                onChange={(event) => setEmail(event.target.value)}
              />
              {invalid('email') ? errorLine : null}
            </div>
          ) : null}
          <div className={fieldClasses}>
            <Label htmlFor="issue-invite-tenant">{text.tenant}</Label>
            {/* BR4.14: the native <select> that u8-admin-feedback drives with selectOption. */}
            <select
              ref={tenantSelect}
              id="issue-invite-tenant"
              className={nativeControlClasses.select}
              value={tenantId}
              disabled={sending}
              aria-invalid={invalid('tenant')}
              aria-describedby={describedBy('tenant')}
              data-testid="issue-invite-tenant"
              onChange={(event) => setTenantId(event.target.value)}
            >
              <option value="">{text.tenantPlaceholder}</option>
              {(tenants ?? []).map((tenant) => (
                <option key={tenant.tenantId} value={tenant.tenantId}>
                  {tenant.name}
                </option>
              ))}
            </select>
          </div>
          <div className={fieldClasses}>
            <Label htmlFor="issue-invite-hours">{text.validity}</Label>
            <Input
              ref={hoursInput}
              id="issue-invite-hours"
              inputMode="numeric"
              value={hours}
              disabled={sending}
              aria-invalid={invalid('hours')}
              aria-describedby={describedBy('hours', 'issue-invite-hours-help')}
              data-testid="issue-invite-hours"
              onChange={(event) => setHours(event.target.value)}
            />
            <p id="issue-invite-hours-help" className={mutedText}>
              {text.validityHelp}
            </p>
          </div>
          {invalid('email') ? null : errorLine}
          <div className={dialogActionsClasses}>
            <Button
              ref={submitButton}
              type="button"
              disabled={sending}
              data-testid="issue-invite-submit"
              onClick={() => void submit()}
            >
              {sending ? text.submitting : text.submit}
            </Button>
            <Button
              type="button"
              variant="outline"
              data-testid="issue-invite-cancel"
              onClick={close}
            >
              {text.cancel}
            </Button>
          </div>
        </div>
      ) : null}
    </Dialog>
  );
}

function fieldsOf(failure: ApiError): string {
  return failure.fields.map((field) => `${field.field}: ${field.message}`).join(' ');
}
