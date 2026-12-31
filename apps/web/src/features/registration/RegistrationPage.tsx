'use client';

import { useCallback, useEffect, useRef, useState, type ReactNode } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import { isTermsReacceptance } from '@/lib/api/guest-api';
import { pageTitleClasses } from '@/components/screen-classes';
import { Logo } from '@/components/shell/Logo';
import { ThemeToggle } from '@/components/shell/ThemeToggle';
import { CanvasButton } from '@/components/ui/canvas/button';
import { CanvasCard } from '@/components/ui/canvas/card';
import { canvasNoticeVariants } from '@/components/ui/canvas/notice';
import { SimpleHeader } from '@/components/ui/canvas/simple-header';
import { useSession } from '@/features/auth/SessionProvider';
import { SignOutButton } from '@/features/auth/SignOutButton';
import { navMessages } from '@/features/dashboard/messages';
import { ExitActions } from '@/features/real/exits/ExitActions';
import { SaleBanner } from '@/features/real/exits/SaleToSignProvider';
import {
  NO_VALUES,
  refusedFields,
  type RegistrationErrors,
  type RegistrationInput,
  type RegistrationValues,
} from '@/features/registration/checks';
import { registrationMessages } from '@/features/registration/messages';
import { RegistrationForm } from '@/features/registration/RegistrationForm';
import { RegistrationNotice, type FormNotice } from '@/features/registration/RegistrationNotice';
import { SupportContact } from '@/features/registration/SupportContact';
import { isExitsOnly, type Standing } from '@/features/standing/standing';
import { cn } from '@/lib/utils';

const text = registrationMessages.existing;

type Panel = 'form' | 'refill' | 'refused' | 'other';

/**
 * 261229-cadastro-usuario U5, `/cadastro` (US3.1, US3.3; F3, F4; SD-4; boards 8 CadastroPendente and 9
 * CadastroRecusado): the registration of who already has an account, or why it was refused, and below it everything the
 * person can still do.
 *
 * What the person types lives only in the state of this component: it stays through a refused field, a limit and a
 * failure; it goes away on success, on a refusal and when the page closes. Nothing is stored, logged or put in the
 * address. A sending never repeats by itself, and a second press while one waits is ignored. Leaving the page is the
 * business of the StandingSwitch: the answer of the sending changes the standing, and the standing changes the screen.
 */
export function RegistrationPage() {
  const api = useApi();
  const { standing, expire, refreshStanding, reportStanding } = useSession();
  const heading = useRef<HTMLHeadingElement>(null);
  const [values, setValues] = useState<RegistrationValues>(NO_VALUES);
  const [refused, setRefused] = useState<RegistrationErrors | null>(null);
  const [notice, setNotice] = useState<FormNotice | null>(null);
  const [sending, setSending] = useState(false);
  const [refilling, setRefilling] = useState(false);
  const waiting = useRef(false);
  const mounted = useRef(true);

  const panel = panelOf(standing, refilling);
  useEffect(() => heading.current?.focus(), [panel]);
  useEffect(() => {
    mounted.current = true;
    return () => {
      mounted.current = false;
    };
  }, []);

  const discard = useCallback(() => {
    setValues(NO_VALUES);
    setRefused(null);
    setNotice(null);
    setRefilling(false);
  }, []);

  /** The answer of the sending already says the standing; a new reading confirms it (F3 item 4). */
  function settle(next: Standing) {
    if (!mounted.current) {
      // The person left the page meanwhile, maybe the account too: only the API may say what holds now.
      void refreshStanding({ fresh: true });
      return;
    }
    discard();
    reportStanding(next);
  }

  async function send(registration: RegistrationInput) {
    if (waiting.current) {
      return;
    }
    waiting.current = true;
    setSending(true);
    setRefused(null);
    setNotice(null);
    try {
      await api.completeRegistration(registration);
      settle({ kind: 'active' });
    } catch (failure) {
      await refuse(failure);
    } finally {
      waiting.current = false;
      if (mounted.current) {
        setSending(false);
      }
    }
  }

  async function refuse(failure: unknown) {
    const error = failure instanceof ApiError ? failure : null;
    if (error?.code === 'REGISTRATION_ALREADY_COMPLETE') {
      settle({ kind: 'active' });
      return;
    }
    if (error?.code === 'UNDERAGE') {
      settle({ kind: 'refused', reason: 'UNDERAGE' });
      return;
    }
    if (error?.code === 'REGISTRATION_NOT_ACCEPTED') {
      settle({ kind: 'refused', reason: 'NOT_ACCEPTED' });
      return;
    }
    if (error?.status === 401) {
      if (mounted.current) {
        expire();
      }
      return;
    }
    if (error?.status === 404) {
      // The registration was turned off: the standing says the account is active, and the page goes to the dashboard.
      const next = await refreshStanding({ fresh: true });
      if (!isExitsOnly(next)) {
        return;
      }
    }
    // The handler of the API layer is already taking the person to the new acceptance.
    if (!mounted.current || isTermsReacceptance(failure)) {
      return;
    }
    const fields = error?.code === 'VALIDATION_FAILED' ? refusedFields(error.fields, 'check') : {};
    if (Object.keys(fields).length > 0) {
      setRefused(fields);
      return;
    }
    setNotice(
      error?.status === 429
        ? { kind: 'limited', seconds: error.retryAfterSeconds }
        : { kind: 'failed' },
    );
  }

  const form = (
    <RegistrationForm
      mode="existing"
      values={values}
      refused={refused}
      busy={sending}
      notice={notice && <RegistrationNotice notice={notice} />}
      onChange={setValues}
      onSubmit={(registration) => void send(registration)}
    />
  );

  return (
    <div className="flex min-h-screen flex-col">
      <SimpleHeader
        brand={<Logo name={navMessages.brand} />}
        actions={
          <>
            <ThemeToggle /> <SignOutButton />
          </>
        }
      />
      <SaleBanner />
      <main
        id="conteudo"
        aria-labelledby="registration-title"
        className="mx-auto grid w-full max-w-[35rem] min-w-0 flex-1 content-start gap-5 px-4 py-6 md:py-10"
      >
        <CanvasCard size="large" className="w-full p-5 md:p-8 [&_p]:my-0">
          <h1
            id="registration-title"
            ref={heading}
            tabIndex={-1}
            data-testid="registration-title"
            className={cn(pageTitleClasses, 'text-[1.75rem] leading-9 font-bold tracking-tight')}
          >
            {panel === 'other'
              ? text.onlyExitsTitle
              : panel === 'refused'
                ? text.refusedTitle
                : text.title}
          </h1>
          {(panel === 'form' || panel === 'refill') && (
            <>
              <p className="text-text-secondary">{text.intro}</p>
              {form}
            </>
          )}
          {panel === 'refill' && (
            <CanvasButton
              type="button"
              variant="secondary"
              className="self-start"
              data-testid="registration-cancel-refill"
              onClick={discard}
            >
              {text.cancelRefill}
            </CanvasButton>
          )}
          {panel === 'refused' && standing?.kind === 'refused' && (
            <RefusedPanel
              underage={standing.reason === 'UNDERAGE'}
              onRefill={() => {
                discard();
                setRefilling(true);
              }}
            />
          )}
          {panel === 'other' && <NoPurchases />}
        </CanvasCard>
        <ExitActions pending={panel === 'form'} />
      </main>
    </div>
  );
}

function panelOf(standing: Standing | null, refilling: boolean): Panel {
  if (standing?.kind === 'pending') {
    return 'form';
  }
  if (standing?.kind === 'refused') {
    return refilling ? 'refill' : 'refused';
  }
  return 'other';
}

function NoPurchases({ children }: { children?: ReactNode }) {
  return (
    <div
      className={cn(canvasNoticeVariants({ variant: 'warning' }), 'flex-col items-start gap-2')}
      data-testid="registration-no-purchases"
    >
      <p className="font-semibold">{text.noPurchases}</p>
      <p>{text.exitsGoOn}</p>
      {children}
    </div>
  );
}

/** Board 9. Only two texts exist: the age, or the neutral one; never that a CPF is already used (NFR4.1). */
function RefusedPanel({ underage, onRefill }: { underage: boolean; onRefill: () => void }) {
  const api = useApi();
  const [email, setEmail] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    api.getCurrentLegalDocuments().then(
      (documents) => {
        if (active) {
          setEmail(documents.deployment.dpoEmail ?? null);
        }
      },
      () => {
        // The contact stays reachable by the link to the policy, which SupportContact shows without an e-mail.
        if (active) {
          setEmail(null);
        }
      },
    );
    return () => {
      active = false;
    };
  }, [api]);

  return (
    <>
      <p className="text-text-secondary" data-testid="registration-refused-reason">
        {underage ? text.underage : text.refused}
      </p>
      <NoPurchases />
      <SupportContact email={email} label={text.support} />
      <CanvasButton
        type="button"
        className="self-start"
        data-testid="registration-refill"
        onClick={onRefill}
      >
        {text.refill}
      </CanvasButton>
    </>
  );
}
