'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { Account } from '@/lib/api/guest-api';
import { formatClock, formatInstant } from '@/lib/format/format';
import { messages } from '@/lib/i18n/messages';
import { AppShell } from '@/components/shell/AppShell';
import {
  definitionListClasses,
  mutedText,
  noticeClasses,
  pageTitleClasses,
  sectionTitleClasses,
  subTitleClasses,
} from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { useSession } from '@/features/auth/SessionProvider';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { TermsStatusPanel } from '@/features/reacceptance/TermsStatusPanel';
import { DataRequestsSection } from '@/features/data-requests/DataRequestsSection';

const text = messages.account;

type Load = { kind: 'loading' } | { kind: 'error' } | { kind: 'ready'; account: Account };

function Paragraphs({ value, testId }: { value: string; testId: string }) {
  return (
    <div data-testid={testId}>
      {value
        .split(/\n\s*\n/)
        .map((paragraph) => paragraph.trim())
        .filter((paragraph) => paragraph.length > 0)
        .map((paragraph, index) => (
          <p key={index}>{paragraph}</p>
        ))}
    </div>
  );
}

/**
 * S-Conta (US1.5; BR5.1 to BR5.4, BR4.4). The wallet is shown abbreviated as read-only text (there is no unlink or
 * change in the beta), with the provider, the absolute end of the session in the browser's time zone and the accepted
 * terms with their version, date and text. REAL mode is a line of text, never a control. "Sair" ends the session.
 */
export function AccountScreen({ timeZone }: { timeZone?: string }) {
  const status = useRequireSession('/conta');
  const api = useApi();
  const { expire } = useSession();
  const heading = useRef<HTMLHeadingElement>(null);
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const [showTerms, setShowTerms] = useState(false);

  const fetchAccount = useCallback(async () => {
    setLoad({ kind: 'loading' });
    try {
      setLoad({ kind: 'ready', account: await api.getAccount() });
    } catch (failure) {
      if (failure instanceof ApiError && failure.status === 401) {
        expire();
        return;
      }
      setLoad({ kind: 'error' });
    }
  }, [api, expire]);

  useEffect(() => {
    if (status === 'authenticated') {
      void fetchAccount();
    }
  }, [status, fetchAccount]);
  useEffect(() => heading.current?.focus(), []);

  return (
    // 261206-frontend-redesign U2 (W9; BR2.9, BR2.13): the same account in Cards of the theme; the forms of the data
    // requests use Label and Input.
    <AppShell current="account" titleId="account-title" className="grid content-start gap-4">
      <h1 id="account-title" ref={heading} tabIndex={-1} className={pageTitleClasses}>
        {text.title}
      </h1>
      {load.kind === 'loading' && (
        <div className="grid gap-2">
          <p role="status" className="my-0 text-sm" data-testid="account-loading">
            {text.loading}
          </p>
          <Skeleton className="h-32 w-full max-w-3xl" />
        </div>
      )}
      {load.kind === 'error' && (
        <div role="alert" className={noticeClasses('destructive')} data-testid="account-error">
          <h2 className={sectionTitleClasses}>{text.errorTitle}</h2>
          <p>{text.errorBody}</p>
          <button
            type="button"
            className={buttonVariants({ variant: 'outline' })}
            data-testid="account-retry"
            onClick={() => void fetchAccount()}
          >
            {text.retry}
          </button>
        </div>
      )}
      {load.kind === 'ready' && (
        <Card className="max-w-3xl">
          <dl data-testid="account-details" className={definitionListClasses}>
            <dt>{text.wallet}</dt>
            <dd>
              <span data-testid="account-wallet" className="font-mono">
                {load.account.walletAddressMasked}
              </span>
              <p className={mutedText}>{text.walletHelp}</p>
            </dd>
            <dt>{text.provider}</dt>
            <dd data-testid="account-provider">
              {text.providers[load.account.provider] ?? load.account.provider}
            </dd>
            <dt>{text.session}</dt>
            <dd data-testid="account-session">
              {text.sessionEnds(formatClock(new Date(load.account.sessionExpiresAt), timeZone))}
            </dd>
            <dt>{text.terms}</dt>
            <dd>
              {load.account.acceptedTerms ? (
                <>
                  <span data-testid="account-terms-version">
                    {text.termsVersion(load.account.acceptedTerms.version)}
                  </span>{' '}
                  <button
                    type="button"
                    className={buttonVariants({ variant: 'outline', size: 'sm' })}
                    aria-expanded={showTerms}
                    aria-controls="account-terms-detail"
                    data-testid="account-terms-toggle"
                    onClick={() => setShowTerms((shown) => !shown)}
                  >
                    {showTerms ? text.hideTerms : text.viewTerms}
                  </button>
                  {showTerms && (
                    <div
                      id="account-terms-detail"
                      data-testid="account-terms-detail"
                      className="mt-3 grid max-w-[70ch] gap-2 text-sm [&_p]:my-0"
                    >
                      <p data-testid="account-terms-accepted-at">
                        {text.acceptedAt(
                          formatInstant(load.account.acceptedTerms.acceptedAt, timeZone),
                        )}
                      </p>
                      <h2 className={subTitleClasses}>{text.termsTextHeading}</h2>
                      {load.account.acceptedTerms.termsText ? (
                        <Paragraphs
                          value={load.account.acceptedTerms.termsText}
                          testId="account-terms-text"
                        />
                      ) : (
                        <p>{text.textUnavailable}</p>
                      )}
                      <h2 className={subTitleClasses}>{text.riskTextHeading}</h2>
                      {load.account.acceptedTerms.riskNoticeText ? (
                        <Paragraphs
                          value={load.account.acceptedTerms.riskNoticeText}
                          testId="account-risk-text"
                        />
                      ) : (
                        <p>{text.textUnavailable}</p>
                      )}
                    </div>
                  )}
                </>
              ) : (
                <span data-testid="account-no-terms">{text.noTerms}</span>
              )}
            </dd>
            <dt className="sr-only">{text.realMode}</dt>
            <dd data-testid="account-real-mode">{text.realMode}</dd>
          </dl>
        </Card>
      )}
      {/* u3-reacceptance (BR3.10): the situation before the current version and the way to the new acceptance. */}
      {load.kind === 'ready' && <TermsStatusPanel terms={load.account.terms} timeZone={timeZone} />}
      {/* u4-data-requests (T5): the requests of the person as a data subject (LGPD). */}
      {load.kind === 'ready' && <DataRequestsSection timeZone={timeZone} onSessionEnded={expire} />}
    </AppShell>
  );
}
