'use client';

import Link from 'next/link';
import { useCallback, useEffect, useState } from 'react';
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
  sectionTitleClasses,
  subTitleClasses,
  textLinkClasses,
} from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { CardSection } from '@/components/ui/card';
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

  return (
    // 261206-frontend-redesign U2 (W9; BR2.9, BR2.13): the same account in Cards of the theme; the forms of the data
    // requests use Label and Input.
    // 261213-canvas-fidelity U1 (BR2.1, BR2.11): the h1 is drawn by the frame and takes the focus when the screen opens.
    <AppShell
      current="account"
      titleId="account-title"
      title={text.title}
      // 261216-web-canvas-fidelity U1 (BR1.11; board WebConta): no badge in the top bar.
      badge="none"
      focusTitleKey="account"
      className="grid content-start gap-4"
    >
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
      {/* 261213-canvas-fidelity U3 (BR6.1 to BR6.3; deviation 28; WebConta): the card "Seus dados" with the wallet, the
          terms accepted (version, date and the text accepted), the two legal links, the situation of the terms, the
          provider and the session; no line nor action of the REAL. */}
      {load.kind === 'ready' && (
        <CardSection aria-labelledby="account-data-title" className="max-w-3xl">
          <h2 id="account-data-title" className={sectionTitleClasses}>
            {text.yourData}
          </h2>
          <dl data-testid="account-details" className={definitionListClasses}>
            <dt>{text.wallet}</dt>
            <dd>
              <span data-testid="account-wallet" className="font-mono">
                {load.account.walletAddressMasked}
              </span>
              <p className={mutedText}>{text.walletHelp}</p>
            </dd>
            <dt>{text.terms}</dt>
            <dd>
              {load.account.acceptedTerms ? (
                <>
                  <span data-testid="account-terms-version">
                    {text.termsVersion(load.account.acceptedTerms.version)}
                  </span>{' '}
                  <span data-testid="account-terms-accepted-at" className={mutedText}>
                    {text.acceptedAt(
                      formatInstant(load.account.acceptedTerms.acceptedAt, timeZone),
                    )}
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
            <dt>{text.documents}</dt>
            <dd>
              <ul className="my-0 flex list-none flex-wrap gap-x-4 gap-y-1 p-0">
                <li>
                  <Link href="/termos" className={textLinkClasses} data-testid="account-terms-link">
                    {text.termsLink}
                  </Link>
                </li>
                <li>
                  <Link
                    href="/privacidade"
                    className={textLinkClasses}
                    data-testid="account-privacy-link"
                  >
                    {text.privacyLink}
                  </Link>
                </li>
              </ul>
            </dd>
          </dl>
          {/* u3-reacceptance (BR3.10): the situation before the current version and the way to the new acceptance. */}
          <TermsStatusPanel terms={load.account.terms} timeZone={timeZone} />
          <dl className={definitionListClasses}>
            <dt>{text.provider}</dt>
            <dd data-testid="account-provider">
              {text.providers[load.account.provider] ?? load.account.provider}
            </dd>
            <dt>{text.session}</dt>
            <dd data-testid="account-session">
              {text.sessionEnds(formatClock(new Date(load.account.sessionExpiresAt), timeZone))}
            </dd>
          </dl>
        </CardSection>
      )}
      {/* u4-data-requests (T5): the requests of the person as a data subject (LGPD). */}
      {load.kind === 'ready' && <DataRequestsSection timeZone={timeZone} onSessionEnded={expire} />}
    </AppShell>
  );
}
