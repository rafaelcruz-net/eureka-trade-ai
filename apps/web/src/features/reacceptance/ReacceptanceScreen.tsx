'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { useRouter } from 'next/navigation';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { CurrentLegalDocuments } from '@/lib/api/guest-api';
import { Logo } from '@/components/shell/Logo';
import { ThemeToggle } from '@/components/shell/ThemeToggle';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import {
  mutedText,
  noticeClasses,
  pageTitleClasses,
  sectionTitleClasses,
} from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { cn } from '@/lib/utils';
import { useSession } from '@/features/auth/SessionProvider';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { LegalSummary } from '@/features/reacceptance/LegalSummary';
import { reacceptanceMessages } from '@/features/reacceptance/messages';
import {
  hasFullConsent,
  NO_CONSENT,
  TermsConsentBoxes,
  type Consent,
} from '@/features/reacceptance/TermsConsentBoxes';
import { REACCEPTANCE_PATH, safeReturnPath } from '@/features/reacceptance/return-path';
import { isExitsOnly, REGISTRATION_PATH } from '@/features/standing/standing';

const text = reacceptanceMessages;

/** The states of T7: loading, error, ready, submitting; a 409 brings the screen back to loading with a notice. */
type View =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'ready'; documents: CurrentLegalDocuments }
  | { kind: 'submitting'; documents: CurrentLegalDocuments };

type Notice = 'outdated' | 'failed' | null;

/**
 * T7 `/novo-aceite` (F3; BR3.7, BR3.9; NFR2.4, NFR4.1, NFR4.2; US4.1, US4.2). Outside the AppShell with navigation:
 * the person can only read, accept or leave. Shows the summary of the effective current version and the links to the
 * full pages in another tab, the two boxes and "Aceitar e continuar", disabled with the reason in text until both are
 * marked. The boxes are disabled while the documents load, when they fail and while the acceptance is sent.
 *
 * - `200`: back to `returnTo` (already a safe internal path; checked again here);
 * - `409 TERMS_VERSION_OUTDATED`: the documents are loaded again, the boxes unmarked and the change explained;
 * - any other failure: the error in text, the boxes kept.
 *
 * The Idempotency-Key is generated once per submission. Every state is announced in an `aria-live="polite"` region.
 */
export function ReacceptanceScreen({
  returnTo,
  initialDocuments,
  newKey = () => crypto.randomUUID(),
}: {
  returnTo: string;
  initialDocuments?: CurrentLegalDocuments | null;
  newKey?: () => string;
}) {
  useRequireSession(`${REACCEPTANCE_PATH}?${new URLSearchParams({ voltar: returnTo })}`);
  const api = useApi();
  // 261229-cadastro-usuario U5 (F1 item 6): this screen does not wait for the standing of the account.
  const { expire, signedIn, refreshStanding } = useSession();
  const router = useRouter();
  const heading = useRef<HTMLHeadingElement>(null);
  const [view, setView] = useState<View>(
    initialDocuments ? { kind: 'ready', documents: initialDocuments } : { kind: 'loading' },
  );
  const [consent, setConsent] = useState<Consent>(NO_CONSENT);
  const [notice, setNotice] = useState<Notice>(null);

  const loadDocuments = useCallback(async () => {
    setView({ kind: 'loading' });
    try {
      setView({ kind: 'ready', documents: await api.getCurrentLegalDocuments() });
    } catch (failure) {
      console.warn(
        'Legal documents request failed',
        failure instanceof ApiError ? failure.status : 'unknown',
      );
      setView({ kind: 'error' });
    }
  }, [api]);

  useEffect(() => {
    if (!initialDocuments) {
      void loadDocuments();
    }
  }, [initialDocuments, loadDocuments]);
  useEffect(() => heading.current?.focus(), []);

  async function accept() {
    if (view.kind !== 'ready' || !hasFullConsent(consent)) {
      return;
    }
    setNotice(null);
    setView({ kind: 'submitting', documents: view.documents });
    try {
      await api.acceptTerms(view.documents.version, newKey());
      // 261229-cadastro-usuario U5 (F2, SD-1): the standing is read again before leaving, so a person without a
      // registration goes straight to it instead of passing by another screen.
      const standing = await refreshStanding({ fresh: true });
      router.replace(isExitsOnly(standing) ? REGISTRATION_PATH : safeReturnPath(returnTo));
    } catch (failure) {
      await refused(failure, view.documents);
    }
  }

  async function refused(failure: unknown, documents: CurrentLegalDocuments) {
    if (failure instanceof ApiError && failure.code === 'TERMS_VERSION_OUTDATED') {
      setConsent(NO_CONSENT);
      setNotice('outdated');
      await loadDocuments();
      return;
    }
    if (failure instanceof ApiError && failure.status === 401) {
      expire();
      return;
    }
    setNotice('failed');
    setView({ kind: 'ready', documents });
  }

  const documents = view.kind === 'ready' || view.kind === 'submitting' ? view.documents : null;
  const boxesDisabled = view.kind !== 'ready';
  const canAccept = view.kind === 'ready' && hasFullConsent(consent) && signedIn;
  const reason =
    view.kind === 'ready' || view.kind === 'submitting' ? text.bothRequired : text.waitDocuments;

  return (
    // 261206-frontend-redesign U2 (W12; BR2.9, BR2.11): a reading card with the summary, the two native boxes and the
    // button at the end of the content; the order of the keyboard is today's (links, boxes, button).
    // 261216-web-canvas-fidelity U3 (F10; BR3.18; Q10, D3-8; board WebNovoAceite): a column of 720 px without an outer
    // card nor a footer: the h1 of 32 px 700 and its sentence, the two summary cards with their links, the two boxes of
    // today (the version stays single), the sentence of the block and "Aceitar e continuar".
    <div className="flex min-h-screen flex-col" data-testid="reacceptance-page">
      <main
        id="conteudo"
        aria-labelledby="reacceptance-title"
        className="mx-auto w-full max-w-[720px] flex-1 px-4 py-10"
      >
        {/* 261210-restyle-v2 U2 (W12; BR5.1): the header of the screens without a session, with the mark and the "Tema
            escuro" button before the h1 (the Tab order from the title is unchanged), then the card of WebNovoAceite. */}
        <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
          <Logo />
          <ThemeToggle />
        </div>
        <div className="flex flex-col gap-5 [&_p]:my-0" data-testid="reacceptance-column">
          <h1
            id="reacceptance-title"
            ref={heading}
            tabIndex={-1}
            className={cn(pageTitleClasses, 'text-[2rem] leading-tight font-bold tracking-title')}
          >
            {text.title}
          </h1>
          <p className="text-text-secondary">{text.intro}</p>
          <p className={mutedText} data-testid="reacceptance-bots-note">
            {text.botsKeepRunning}
          </p>
          {documents && (
            <p className={mutedText} data-testid="reacceptance-version">
              {text.version(documents.version)}
            </p>
          )}
          <div aria-live="polite" data-testid="reacceptance-live" className="grid gap-2 text-sm">
            {view.kind === 'loading' && <p data-testid="reacceptance-loading">{text.loading}</p>}
            {view.kind === 'submitting' && (
              <p data-testid="reacceptance-submitting">{text.submitting}</p>
            )}
            {notice === 'outdated' && (
              <p className={noticeClasses('warning')} data-testid="reacceptance-outdated">
                {text.outdated}
              </p>
            )}
            {notice === 'failed' && (
              <p className={noticeClasses('destructive')} data-testid="reacceptance-failed">
                {text.failed}
              </p>
            )}
          </div>
          {view.kind === 'error' && (
            <div className={noticeClasses('destructive')} data-testid="reacceptance-error">
              <h2 className={sectionTitleClasses}>{text.errorTitle}</h2>
              <p>{text.errorBody}</p>
              <button
                type="button"
                className={buttonVariants({ variant: 'outline' })}
                data-testid="reacceptance-retry"
                onClick={() => void loadDocuments()}
              >
                {text.retry}
              </button>
            </div>
          )}
          {documents && <LegalSummary documents={documents} idPrefix="reacceptance" />}
          <TermsConsentBoxes
            idPrefix="reacceptance"
            consent={consent}
            disabled={boxesDisabled}
            onChange={setConsent}
          />
          <button
            type="button"
            data-testid="reacceptance-accept"
            disabled={!canAccept}
            aria-describedby={canAccept ? undefined : 'reacceptance-accept-reason'}
            className={cn(canvasButtonVariants({ variant: 'primary' }), 'self-start')}
            onClick={() => void accept()}
          >
            {text.accept}
          </button>
          {!canAccept && (
            <p
              id="reacceptance-accept-reason"
              data-testid="reacceptance-accept-reason"
              className="text-support text-muted-foreground"
            >
              {reason}
            </p>
          )}
        </div>
      </main>
    </div>
  );
}
