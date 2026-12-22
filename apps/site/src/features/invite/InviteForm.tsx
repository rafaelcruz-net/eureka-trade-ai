import { CircleAlert, CircleCheck } from 'lucide-react';
import { useEffect, useRef, useState, type FormEvent } from 'react';
import { primaryPill } from '@/components/pill';
import { parseEmail } from '@/features/invite/email';
import { INVITE_FIELD_ID, INVITE_ID, INVITE_RECEIVED_ID } from '@/features/invite/ids';
import { sendInvite } from '@/features/invite/send-invite';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';

/** The states of functional-spec.md; "not loaded" is `inactive` for more than 10 seconds, shown by CSS alone. */
type Phase = 'inactive' | 'ready' | 'invalid' | 'sending' | 'failed' | 'received';

const text = messages.invite;
const ERROR_ID = 'erro-do-e-mail';
const FAILURE_ID = 'falha-do-envio';

/**
 * 261221-site-comercial U1 (F2, BR4.4 to BR4.9, SD-10, SD-11): the form of the request for an invite.
 *
 * In the generated HTML the field and the button are disabled; only the script of the site turns them on, already in
 * charge of the send, so the browser never sends the form by itself and the e-mail never reaches the address of the
 * page (the field has no `name` either). One send at a time; a failure keeps the e-mail in the field.
 */
export function InviteForm({ apiOrigin }: { apiOrigin: string }) {
  const [phase, setPhase] = useState<Phase>('inactive');
  const [email, setEmail] = useState('');
  const [refusals, setRefusals] = useState(0);
  const field = useRef<HTMLInputElement>(null);
  const button = useRef<HTMLButtonElement>(null);
  const received = useRef<HTMLParagraphElement>(null);

  useEffect(() => {
    setPhase('ready');
  }, []);

  // The button is off while the send runs, so the focus moves only after the new state is on the page.
  useEffect(() => {
    if (phase === 'failed') {
      button.current?.focus();
    } else if (phase === 'received') {
      received.current?.focus();
    }
  }, [phase]);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (phase === 'inactive' || phase === 'sending') {
      return;
    }
    const normalized = parseEmail(email);
    if (normalized === null) {
      setPhase('invalid');
      setRefusals((count) => count + 1);
      field.current?.focus();
      return;
    }
    setPhase('sending');
    setPhase((await sendInvite(apiOrigin, normalized)) === 'accepted' ? 'received' : 'failed');
  }

  if (phase === 'received') {
    return (
      <p
        id={INVITE_ID}
        className="m-0 flex max-w-hero-text items-start gap-2.5 rounded-inner bg-badge-success-bg px-4 py-3.5 text-base font-semibold text-badge-success-fg"
        data-testid="invite-received"
      >
        <CircleCheck aria-hidden="true" size={20} className="mt-0.5 flex-none" />
        <span id={INVITE_RECEIVED_ID} ref={received} role="status" tabIndex={-1}>
          {text.received}
        </span>
      </p>
    );
  }

  const inactive = phase === 'inactive';
  const sending = phase === 'sending';
  const invalid = phase === 'invalid';
  const failed = phase === 'failed';
  return (
    <div className="max-w-hero-text">
      <form
        id={INVITE_ID}
        aria-label={text.formName}
        noValidate
        className="grid grid-cols-1 gap-x-2.5 min-[480px]:grid-cols-[minmax(0,1fr)_auto]"
        data-testid="invite-form"
        data-state={phase}
        onSubmit={submit}
      >
        <label
          htmlFor={INVITE_FIELD_ID}
          className="col-span-full mb-1.5 text-support font-semibold text-text-secondary"
        >
          {text.label}
        </label>
        <input
          ref={field}
          id={INVITE_FIELD_ID}
          type="email"
          inputMode="email"
          autoComplete="email"
          placeholder={text.placeholder}
          value={email}
          disabled={inactive}
          readOnly={sending}
          aria-invalid={invalid}
          aria-describedby={invalid ? ERROR_ID : undefined}
          className={cn(
            'min-h-13 w-full min-w-0 rounded-inner border bg-card px-4 text-[16px] font-normal text-foreground placeholder:text-muted-foreground',
            invalid ? 'border-destructive' : 'border-field-border',
            failed && 'col-span-full',
          )}
          data-testid="invite-email"
          onChange={(event) => setEmail(event.target.value)}
        />
        {/* One region for the two messages, on the page before either enters it, so a screen reader announces them even
            when the focus does not move (Enter in the field). Each refusal is a new element, so it is announced again. */}
        <div
          role="status"
          className={invalid || failed ? cn('col-span-full', failed && 'mt-2.5') : 'sr-only'}
        >
          {invalid && (
            <p
              key={refusals}
              id={ERROR_ID}
              className="m-0 mt-2 flex items-start gap-2 text-sm font-semibold text-destructive"
              data-testid="invite-email-error"
            >
              <CircleAlert aria-hidden="true" size={18} className="mt-0.5 flex-none" />
              <span>{text.invalidEmail}</span>
            </p>
          )}
          {failed && (
            <p
              id={FAILURE_ID}
              className="m-0 flex items-start gap-2 text-sm font-semibold text-destructive"
              data-testid="invite-failure"
            >
              <CircleAlert aria-hidden="true" size={18} className="mt-0.5 flex-none" />
              <span>{text.failed}</span>
            </p>
          )}
        </div>
        <button
          ref={button}
          type="submit"
          disabled={inactive || sending}
          aria-describedby={failed ? FAILURE_ID : undefined}
          className={primaryPill(
            cn(
              'mt-2.5 min-h-13 px-6.5 text-[16px]',
              failed
                ? 'min-[480px]:col-span-full min-[480px]:justify-self-start'
                : 'min-[480px]:col-start-2 min-[480px]:row-start-2 min-[480px]:mt-0',
              sending && 'opacity-70',
            ),
          )}
          data-testid="invite-submit"
        >
          {sending ? text.sending : text.submit}
        </button>
      </form>
      {inactive && (
        <p
          className="invisible m-0 max-h-0 animate-form-not-loaded overflow-hidden text-sm font-semibold text-destructive"
          data-testid="invite-not-loaded"
        >
          {text.notLoaded}
        </p>
      )}
    </div>
  );
}
