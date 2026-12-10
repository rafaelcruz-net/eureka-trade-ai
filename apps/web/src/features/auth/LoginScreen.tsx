'use client';

import { useEffect, useRef, useState } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import { useApi } from '@/lib/api/ApiProvider';
import { messages } from '@/lib/i18n/messages';
import { rejectionKey, safeOrigin, signInWithWallet } from '@/features/auth/login-flow';
import { useSession } from '@/features/auth/SessionProvider';
import { watchWallets, type WalletPort } from '@/features/auth/wallets';
import { CircleAlert, Clock, ShieldCheck, Wallet } from 'lucide-react';
import { Logo } from '@/components/shell/Logo';
import { ThemeToggle } from '@/components/shell/ThemeToggle';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';

type State = { kind: 'idle' } | { kind: 'signing' } | { kind: 'rejected'; key: string };

/**
 * S1 Entrada: connect Phantom or Solflare, sign, and go back to the screen of origin. States: no wallet installed,
 * signing, rejected (text messages) and session expired. There is no field for a secret phrase or a key.
 */
export function LoginScreen({
  walletSource = watchWallets,
}: {
  walletSource?: typeof watchWallets;
}) {
  const api = useApi();
  const session = useSession();
  const router = useRouter();
  const params = useSearchParams();
  const [wallets, setWallets] = useState<WalletPort[]>([]);
  const [state, setState] = useState<State>({ kind: 'idle' });
  const heading = useRef<HTMLHeadingElement>(null);
  const origin = safeOrigin(params.get('origem'));
  const expired = params.get('expirada') === '1';

  useEffect(() => walletSource(setWallets), [walletSource]);
  useEffect(() => heading.current?.focus(), []);

  async function connect(wallet: WalletPort) {
    setState({ kind: 'signing' });
    try {
      session.signIn(await signInWithWallet(wallet, api));
      router.replace(origin);
    } catch (failure) {
      setState({ kind: 'rejected', key: rejectionKey(failure) });
    }
  }

  const text = messages.login;
  // 261206-frontend-redesign U1 (W1; BR1.15, BR1.18; AC1.4.1): a centered card with the same texts, order of the wallets,
  // states, roles and test ids of today; the warnings and the refusal are Alerts of the theme.
  // 261210-restyle-v2 U1 (W1; BR2.4, BR6.1; US1.2, US1.6): the central card of the canvas (radius of 24 px), the
  // header with the brand and the "Tema escuro" button (before the h1, so the Tab order from the title is unchanged)
  // and the wallets as primary pill buttons.
  return (
    <main
      id="conteudo"
      aria-labelledby="login-title"
      className="mx-auto flex min-h-[calc(100dvh-4rem)] w-full max-w-[26.25rem] flex-col justify-center px-4 py-10"
    >
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <Logo />
        <ThemeToggle />
      </div>
      <Card className="gap-5 rounded-xl p-6 md:p-9">
        <h1
          id="login-title"
          ref={heading}
          tabIndex={-1}
          className="m-0 text-[1.75rem] leading-9 font-bold tracking-tight outline-none focus-visible:ring-2 focus-visible:ring-ring"
        >
          {text.title}
        </h1>
        {expired && (
          <Alert role="alert" variant="warning" data-testid="login-session-expired">
            <Clock aria-hidden="true" />
            <AlertDescription className="text-foreground">{text.sessionExpired}</AlertDescription>
          </Alert>
        )}
        <p className="m-0 text-[0.9375rem] leading-6 text-text-secondary">{text.intro}</p>
        <Alert variant="default">
          <ShieldCheck aria-hidden="true" />
          <AlertDescription>
            <p className="m-0 text-muted-foreground">{text.neverAskSecret}</p>
          </AlertDescription>
        </Alert>

        {wallets.length === 0 ? (
          <Alert role="status" data-testid="login-no-wallet">
            <Wallet aria-hidden="true" />
            <AlertDescription className="text-foreground">
              <p className="m-0">{text.noWallet}</p>
              <p className="m-0 text-muted-foreground">{text.noWalletHelp}</p>
            </AlertDescription>
          </Alert>
        ) : (
          <ul
            aria-label="Carteiras disponíveis"
            className="m-0 grid list-none gap-2 p-0"
            data-testid="login-wallet-list"
          >
            {wallets.map((wallet) => (
              <li key={wallet.name}>
                <Button
                  type="button"
                  size="lg"
                  className="w-full"
                  data-testid={`login-connect-${wallet.provider.toLowerCase()}`}
                  disabled={state.kind === 'signing'}
                  onClick={() => void connect(wallet)}
                >
                  <Wallet aria-hidden="true" />
                  {text.connectWith(wallet.name)}
                </Button>
              </li>
            ))}
          </ul>
        )}

        {state.kind === 'signing' && (
          <div className="flex items-center gap-3">
            <Skeleton className="size-4 rounded-full" />
            <p role="status" className="m-0 text-sm" data-testid="login-signing">
              {text.signing}
            </p>
          </div>
        )}
        {state.kind === 'rejected' && (
          <Alert role="alert" variant="destructive" data-testid="login-rejected">
            <CircleAlert aria-hidden="true" />
            <AlertTitle>
              <h2 className="m-0 text-base font-semibold">{text.rejectedTitle}</h2>
            </AlertTitle>
            <AlertDescription className="text-foreground">
              <p className="m-0" data-testid="login-rejected-reason">
                {text.rejected[state.key] ?? text.rejected.GENERIC}
              </p>
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="mt-2"
                data-testid="login-retry"
                onClick={() => setState({ kind: 'idle' })}
              >
                {text.tryAgain}
              </Button>
            </AlertDescription>
          </Alert>
        )}
      </Card>
    </main>
  );
}
