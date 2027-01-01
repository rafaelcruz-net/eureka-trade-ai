'use client';

import Link from 'next/link';
import { useCallback, useEffect, useState, type ReactNode } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { Account } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { AppShell } from '@/components/shell/AppShell';
import { CanvasButton, canvasTextLinkClasses } from '@/components/ui/canvas/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { useSession } from '@/features/auth/SessionProvider';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { TermsStatusPanel } from '@/features/reacceptance/TermsStatusPanel';
import { DataRequestsSection } from '@/features/data-requests/DataRequestsSection';
import { RegistrationSection } from '@/features/registration/RegistrationSection';

const text = messages.account;

type Load = { kind: 'loading' } | { kind: 'error' } | { kind: 'ready'; account: Account };

/** A calendar day in the time zone of the person ("02/12/2026"); the instant travels in UTC. */
export function dayOf(iso: string, timeZone?: string): string {
  return new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeZone }).format(new Date(iso));
}

/**
 * S-Conta (US1.5; BR5.1 to BR5.4, BR4.4). The wallet is shown abbreviated as read-only text (there is no unlink or
 * change in the beta) and the accepted terms with their version and date. "Sair" ends the session (in the frame).
 *
 * 261216-web-canvas-fidelity U3 (F9; BR3.9, BR3.16, BR3.20; Q9, D3-7; board WebConta): rebuilt from its board, in a
 * column of 960 px. "Seus dados" has three boxes side by side (Carteira in Mono, "Conta criada em" from `createdAt` in the
 * zone of the person, "Termos aceitos" with the version and the date) and the sentence "Leia os Termos de uso e a
 * Política de privacidade." with the two text links; the situation before the current version of the terms (the way to
 * the new acceptance) stays below them. Then "Pedidos sobre os seus dados (LGPD)". Gone (Q9): the provider, the session,
 * "ver/ocultar" the accepted texts, the introduction and the help.
 */
export function AccountScreen({ timeZone }: { timeZone?: string }) {
  const status = useRequireSession('/conta');
  const api = useApi();
  const { expire } = useSession();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  /** 261229-cadastro-usuario U6 (BR1.2): how many times the person asked for a request of correction. */
  const [corrections, setCorrections] = useState(0);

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
    // 261213-canvas-fidelity U1 (BR2.1, BR2.11): the h1 is drawn by the frame and takes the focus when the screen opens.
    <AppShell
      current="account"
      titleId="account-title"
      title={text.title}
      // 261216-web-canvas-fidelity U1 (BR1.11; board WebConta): no badge in the top bar.
      badge="none"
      focusTitleKey="account"
      className="flex max-w-account flex-col gap-6"
    >
      {/* 261229-cadastro-usuario U6 (US4.1; BR6.1, PD-5): reads by itself, so neither part waits for the other. */}
      {status === 'authenticated' && (
        <RegistrationSection
          onSessionEnded={expire}
          onAskCorrection={
            load.kind === 'ready' ? () => setCorrections((count) => count + 1) : undefined
          }
        />
      )}
      {load.kind === 'loading' && (
        <CanvasCard>
          <p role="status" aria-busy="true" className="my-0 text-sm" data-testid="account-loading">
            {text.loading}
          </p>
        </CanvasCard>
      )}
      {load.kind === 'error' && (
        <CanvasNotice role="alert" variant="warning" data-testid="account-error">
          <h2 className="my-0 text-base font-bold">{text.errorTitle}</h2>
          <p>{text.errorBody}</p>
          <CanvasButton
            type="button"
            variant="secondary"
            size="sm"
            className="mt-2"
            data-testid="account-retry"
            onClick={() => void fetchAccount()}
          >
            {text.retry}
          </CanvasButton>
        </CanvasNotice>
      )}
      {load.kind === 'ready' && (
        <CanvasCard as="section" aria-labelledby="account-data-title">
          <h2 id="account-data-title" className={canvasCardTitleClasses}>
            {text.yourData}
          </h2>
          <dl
            data-testid="account-details"
            className="m-0 grid grid-cols-[repeat(auto-fit,minmax(220px,1fr))] gap-3"
          >
            <DataBox label={text.wallet}>
              <span data-testid="account-wallet" className="font-mono">
                {load.account.walletAddressMasked}
              </span>
            </DataBox>
            <DataBox label={text.createdAt}>
              <time dateTime={load.account.createdAt} data-testid="account-created-at">
                {dayOf(load.account.createdAt, timeZone)}
              </time>
            </DataBox>
            <DataBox label={text.terms}>
              {load.account.acceptedTerms ? (
                <span data-testid="account-terms-version">
                  {text.termsAccepted(
                    load.account.acceptedTerms.version,
                    dayOf(load.account.acceptedTerms.acceptedAt, timeZone),
                  )}
                </span>
              ) : (
                <span data-testid="account-no-terms">{text.noTerms}</span>
              )}
            </DataBox>
          </dl>
          <p className="my-0 text-text-secondary" data-testid="account-documents">
            {text.readBefore}
            <Link href="/termos" className={canvasTextLinkClasses} data-testid="account-terms-link">
              {text.termsLink}
            </Link>
            {text.readBetween}
            <Link
              href="/privacidade"
              className={canvasTextLinkClasses}
              data-testid="account-privacy-link"
            >
              {text.privacyLink}
            </Link>
            {text.readAfter}
          </p>
          {/* u3-reacceptance (BR3.10): the situation before the current version and the way to the new acceptance. */}
          <TermsStatusPanel terms={load.account.terms} timeZone={timeZone} />
        </CanvasCard>
      )}
      {/* u4-data-requests (T5): the requests of the person as a data subject (LGPD). */}
      {load.kind === 'ready' && (
        <DataRequestsSection
          timeZone={timeZone}
          onSessionEnded={expire}
          corrections={corrections}
        />
      )}
    </AppShell>
  );
}

/** One box of "Seus dados": the chip surface, radius 14, 14 px 16 px; the label 13 px muted, the value 15 px 600. */
function DataBox({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="flex min-w-0 flex-col gap-1 rounded-inner bg-muted px-4 py-3.5 [overflow-wrap:anywhere]">
      <dt className="text-support text-muted-foreground">{label}</dt>
      <dd className="m-0 font-semibold">{children}</dd>
    </div>
  );
}
