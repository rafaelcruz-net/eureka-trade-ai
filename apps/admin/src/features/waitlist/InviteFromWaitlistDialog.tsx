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
import { useApi } from '@/lib/api/ApiProvider';
import type { Invite, TenantOption, WaitlistRequest } from '@/lib/api/admin-api';
import { ApiError } from '@/lib/api/client';
import { dateTime } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { actionFailure } from '@/features/waitlist/action-result';
import { RequestEmail } from '@/features/waitlist/RequestEmail';

const common = messages.waitlist;
const text = messages.waitlist.inviteDialog;
const DEFAULT_HOURS = 7 * 24;
const MAX_HOURS = 30 * 24;

type Outcome =
  /** The link, shown once. */
  | { kind: 'link'; code: string }
  /** The invitation exists and its link is gone (BR2.7); without the invitation after a conflict of the key. */
  | { kind: 'lost'; invite: Invite | null };

/**
 * 261221-site-comercial U3 (US4.2; BR2.6, BR2.7, BR4.1 to BR4.3; mockup T7): the invitation of a request of the
 * waitlist, with the tenant and the validity of the dialog of "Convites". The key is born with the dialog and the
 * instant of the validity with the first attempt, so a new attempt without changes repeats exactly the same call. While
 * the call runs nothing closes the dialog, because its answer is the only one with the link.
 */
export function InviteFromWaitlistDialog({
  request,
  guestAppOrigin,
  timeZone,
  onClose,
  onLeft,
  onGone,
  onFailure,
  now = () => Date.now(),
  returnFocusTo,
}: {
  request: WaitlistRequest;
  guestAppOrigin: string;
  timeZone: string;
  /** `uncertain`: an attempt had no answer, so the list may be outdated. */
  onClose: (uncertain: boolean) => void;
  /** The invitation exists: the row leaves the list behind the dialog. */
  onLeft: () => void;
  onGone: () => void;
  onFailure: (failure: unknown) => boolean;
  now?: () => number;
  returnFocusTo?: HTMLElement | null;
}) {
  const api = useApi();
  const [key] = useState(() => api.newKey());
  const [tenants, setTenants] = useState<TenantOption[] | null>(null);
  const [tenantId, setTenantId] = useState('');
  const [hours, setHours] = useState(String(DEFAULT_HOURS));
  const [error, setError] = useState<string | null>(null);
  const [sending, setSending] = useState(false);
  const [outcome, setOutcome] = useState<Outcome | null>(null);
  const [copied, setCopied] = useState<string | null>(null);
  const running = useRef(false);
  const attempt = useRef<{ tenantId: string; hours: number; expiresAt: string } | null>(null);
  const uncertainSince = useRef<string | null>(null);
  const submitButton = useRef<HTMLButtonElement>(null);
  const resultButton = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    api
      .listTenants()
      .then(setTenants)
      .catch((failure: unknown) => {
        if (!onFailure(failure)) {
          setError(text.tenantsError);
        }
      });
  }, [api, onFailure]);

  // The disabled button loses the focus while the call runs: it comes back to it, or goes to the result.
  const settled = outcome !== null ? 'result' : error !== null && !sending ? 'error' : null;
  useEffect(() => {
    if (settled === 'result') {
      resultButton.current?.focus();
    } else if (settled === 'error' && document.activeElement === document.body) {
      submitButton.current?.focus();
    }
  }, [settled]);

  async function submit() {
    if (running.current) {
      return;
    }
    const validHours = /^\d{1,3}$/.test(hours) ? parseInt(hours, 10) : -1;
    if (!tenantId) {
      setError(text.tenantRequired);
      return;
    }
    if (validHours < 1 || validHours > MAX_HOURS) {
      setError(text.validityInvalid);
      return;
    }
    const startedAt = now();
    const previous = attempt.current;
    if (previous?.tenantId !== tenantId || previous.hours !== validHours) {
      attempt.current = {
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
      const invite = await api.inviteFromWaitlist(request.requestId, { tenantId, expiresAt }, key);
      setOutcome(invite.code ? { kind: 'link', code: invite.code } : { kind: 'lost', invite });
      onLeft();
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
    if (kind === 'gone') {
      onGone();
    } else if (kind === 'uncertain' || kind === 'in-progress') {
      uncertainSince.current ??= startedAt;
      setError(kind === 'uncertain' ? common.uncertain : common.inProgress);
    } else if (kind === 'different-content' && uncertainSince.current !== null) {
      setOutcome({ kind: 'lost', invite: null });
      onLeft();
    } else {
      setError(refusalText(failure));
    }
  }

  function close() {
    if (!running.current) {
      onClose(outcome === null && uncertainSince.current !== null);
    }
  }

  const link =
    outcome?.kind === 'link' ? `${guestAppOrigin.replace(/\/+$/, '')}/convite/${outcome.code}` : '';

  async function copyLink() {
    try {
      await navigator.clipboard.writeText(link);
      setCopied(text.linkCopied);
    } catch {
      setCopied(text.linkCopyFailed);
    }
  }

  const closeButton = (
    <div className={dialogActionsClasses}>
      <Button
        ref={outcome?.kind === 'lost' ? resultButton : undefined}
        type="button"
        variant="outline"
        data-testid="waitlist-invite-close"
        onClick={close}
      >
        {common.close}
      </Button>
    </div>
  );

  return (
    <Dialog
      title={outcome === null ? text.title : text.issuedTitle}
      testId="waitlist-invite-dialog"
      onClose={close}
      returnFocusTo={returnFocusTo}
    >
      {outcome === null ? (
        <div className={formClasses}>
          <RequestEmail label={text.requestEmail} email={request.email} />
          {/* 261229-cadastro-usuario U2 (BR5.4): with the registration on or off. */}
          <p className={mutedText} data-testid="waitlist-invite-email-fixed">
            {text.emailFixed}
          </p>
          <p className={noticeClasses('default')} data-testid="waitlist-invite-leaves">
            {text.leaves}
          </p>
          <div className={fieldClasses}>
            <Label htmlFor="waitlist-invite-tenant">{text.tenant}</Label>
            <select
              id="waitlist-invite-tenant"
              className={nativeControlClasses.select}
              value={tenantId}
              disabled={sending}
              data-testid="waitlist-invite-tenant"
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
            <Label htmlFor="waitlist-invite-hours">{text.validity}</Label>
            <Input
              id="waitlist-invite-hours"
              inputMode="numeric"
              value={hours}
              disabled={sending}
              aria-describedby="waitlist-invite-hours-help"
              data-testid="waitlist-invite-hours"
              onChange={(event) => setHours(event.target.value)}
            />
            <p id="waitlist-invite-hours-help" className={mutedText}>
              {text.validityHelp}
            </p>
          </div>
          {error ? (
            <p role="alert" className={fieldErrorText} data-testid="waitlist-invite-error">
              {error}
            </p>
          ) : null}
          <div className={dialogActionsClasses}>
            <Button
              type="button"
              variant="outline"
              disabled={sending}
              data-testid="waitlist-invite-cancel"
              onClick={close}
            >
              {common.cancel}
            </Button>
            <Button
              ref={submitButton}
              type="button"
              disabled={sending}
              data-testid="waitlist-invite-submit"
              onClick={() => void submit()}
            >
              {sending ? text.submitting : text.submit}
            </Button>
          </div>
        </div>
      ) : outcome.kind === 'link' ? (
        <div className={formClasses}>
          <div className={fieldClasses}>
            <Label htmlFor="waitlist-invite-link">{text.link}</Label>
            <Input
              id="waitlist-invite-link"
              readOnly
              value={link}
              data-testid="waitlist-invite-link"
            />
            <div>
              <Button
                ref={resultButton}
                type="button"
                data-testid="waitlist-invite-copy"
                onClick={() => void copyLink()}
              >
                {text.copyLink}
              </Button>
            </div>
            <p role="status" className={mutedText} data-testid="waitlist-invite-copied">
              {copied}
            </p>
          </div>
          <RequestEmail label={`${text.email}:`} email={request.email} />
          <p role="status" className={bodyText} data-testid="waitlist-invite-issued">
            {text.sendLink}
          </p>
          {closeButton}
        </div>
      ) : (
        <div className={formClasses}>
          <div role="alert" className={noticeClasses('warning')} data-testid="waitlist-invite-lost">
            <p>{text.lost}</p>
            <p>
              {outcome.invite
                ? text.lostInvite(
                    outcome.invite.codeSuffix,
                    dateTime(outcome.invite.createdAt, timeZone),
                  )
                : text.lostUnknown(dateTime(uncertainSince.current!, timeZone))}
            </p>
          </div>
          <RequestEmail label={`${text.email}:`} email={request.email} />
          {closeButton}
        </div>
      )}
    </Dialog>
  );
}

/** A refusal in Portuguese, naming the choice that was refused (BR4.2). */
function refusalText(failure: unknown): string {
  const fields = failure instanceof ApiError ? failure.fields.map((field) => field.field) : [];
  if (fields.includes('tenantId')) {
    return text.tenantRefused;
  }
  return fields.includes('expiresAt') ? text.validityRefused : text.failed;
}
