'use client';

import { useEffect, useRef, useState } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import { useApi } from '@/lib/api/ApiProvider';
import { messages } from '@/lib/i18n/messages';
import { rejectionKey, safeOrigin, signInWithWallet } from '@/features/auth/login-flow';
import { useSession } from '@/features/auth/SessionProvider';
import { watchWallets, type WalletPort } from '@/features/auth/wallets';
import { CircleAlert, Clock, Shield, Wallet } from 'lucide-react';
import Link from 'next/link';
import { ThemeToggle } from '@/components/shell/ThemeToggle';
import { textLinkClasses } from '@/components/screen-classes';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { CanvasButton, canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasCard } from '@/components/ui/canvas/card';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { Skeleton } from '@/components/ui/skeleton';

type State =
  | { kind: 'idle' }
  | { kind: 'signing' }
  | { kind: 'rejected'; key: string }
  // 261213-canvas-fidelity U1 (BR4.3): "Conectar Phantom" was chosen without a Phantom in the browser.
  | { kind: 'noPhantom' };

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
  // 261213-canvas-fidelity U1 (BR4.3): "Conectar Phantom" is always in the list, even without a detected Phantom; then
  // the button explains that no compatible wallet was found instead of connecting.
  const phantomDetected = wallets.some((wallet) => wallet.provider === 'PHANTOM');
  const missingWallet = wallets.length === 0 || state.kind === 'noPhantom';
  // 261206-frontend-redesign U1 (W1; BR1.15, BR1.18; AC1.4.1): a centered card with the same texts, order of the wallets,
  // states, roles and test ids of today; the warnings and the refusal are Alerts of the theme.
  // 261210-restyle-v2 U1 (W1; BR2.4, BR6.1; US1.2, US1.6): the central card of the canvas (radius of 24 px), the
  // header with the brand and the "Tema escuro" button (before the h1, so the Tab order from the title is unchanged)
  // and the wallets as primary pill buttons.
  // 261213-canvas-fidelity U1 (BR4.1 to BR4.3, BR2.8; artboard Entrar): the presentation panel "Sobre o MemeTrade"
  // beside the card when both fit, the panel on top and compact below 768 px, in the order of the HTML; the card keeps
  // the single h1 "Entrar", the list "Carteiras disponíveis" and the two public legal links.
  // 261216-web-canvas-fidelity U1 (BR1.8; US1.5; artboard Entrar): the board itself, with the kit of the canvas: the
  // brand of 36 px with "MemeTrade Analytics", the sentence of 44 px (28 px on a phone), the large card of 420 px with
  // the shadow of the theme, the notice of the canvas, "Conectar Phantom" of 52 px and the line "Ao entrar, você aceita
  // os Termos de uso e a Política de privacidade." with the two links, only informative (the sign-in records no
  // acceptance). The whole screen has a line height of 1.55. The Tab order stays: skip link, "Tema escuro", "Conectar
  // Phantom", "Termos de uso", "Política de privacidade".
  return (
    <div className="flex min-h-screen flex-wrap leading-[1.55]" data-testid="login-page">
      <section
        aria-label={text.hero.label}
        className="flex min-w-0 flex-[1_1_30rem] flex-col justify-between gap-6 bg-hero p-6 md:gap-12 md:p-14"
        data-testid="login-hero"
      >
        <div className="flex flex-wrap items-center gap-2.5">
          <span
            className="inline-flex items-center gap-2.5 font-bold text-foreground"
            data-testid="login-brand"
          >
            <span
              aria-hidden="true"
              className="inline-flex size-9 items-center justify-center rounded-[11px] bg-primary text-primary-foreground"
            >
              M
            </span>
            <span className="text-lg">{text.brand}</span>
          </span>
          <span className="ml-auto">
            <ThemeToggle
              className={canvasButtonVariants({ variant: 'secondary', size: 'toggle' })}
            />
          </span>
        </div>
        <div className="flex max-w-[32.5rem] flex-col gap-3 md:gap-5">
          <p
            className="m-0 text-[1.75rem] leading-[1.12] font-bold tracking-[-0.03em] md:text-[2.75rem]"
            data-testid="login-headline"
          >
            {text.hero.headline}
          </p>
          <p className="m-0 text-base text-text-secondary md:text-[1.0625rem]">{text.hero.body}</p>
        </div>
        <ul className="m-0 flex list-none flex-wrap gap-3 p-0 text-[0.8125rem] text-text-secondary">
          {text.hero.pills.map((pill) => (
            <li key={pill} className="rounded-full border border-hero-border px-3.5 py-1.5">
              {pill}
            </li>
          ))}
        </ul>
      </section>
      <main
        id="conteudo"
        aria-labelledby="login-title"
        className="flex min-w-0 flex-[1_1_30rem] items-center justify-center px-4 py-10 md:px-6 md:py-14"
      >
        <CanvasCard
          size="large"
          className="w-full max-w-[26.25rem] p-6 md:p-9"
          data-testid="login-card"
        >
          <h1
            id="login-title"
            ref={heading}
            tabIndex={-1}
            className="m-0 text-[1.75rem] font-bold tracking-title outline-none focus-visible:ring-2 focus-visible:ring-ring"
          >
            {text.title}
          </h1>
          {expired && (
            <Alert role="alert" variant="warning" data-testid="login-session-expired">
              <Clock aria-hidden="true" />
              <AlertDescription className="text-foreground">{text.sessionExpired}</AlertDescription>
            </Alert>
          )}
          <p className="m-0 text-text-secondary">{text.intro}</p>
          <CanvasNotice icon={Shield} data-testid="login-notice">
            <p>{text.neverAskSecret}</p>
          </CanvasNotice>

          <ul
            aria-label={text.walletsLabel}
            className="m-0 grid list-none gap-2 p-0"
            data-testid="login-wallet-list"
          >
            {!phantomDetected && (
              <li key="phantom">
                <CanvasButton
                  type="button"
                  size="lg"
                  className="w-full gap-2.5"
                  data-testid="login-connect-phantom"
                  aria-describedby={missingWallet ? 'login-no-wallet' : undefined}
                  onClick={() => setState({ kind: 'noPhantom' })}
                >
                  <Wallet aria-hidden="true" strokeWidth={1.8} />
                  {text.connectWith(text.phantom)}
                </CanvasButton>
              </li>
            )}
            {wallets.map((wallet) => (
              <li key={wallet.name}>
                <CanvasButton
                  type="button"
                  size="lg"
                  className="w-full gap-2.5"
                  data-testid={`login-connect-${wallet.provider.toLowerCase()}`}
                  disabled={state.kind === 'signing'}
                  onClick={() => void connect(wallet)}
                >
                  <Wallet aria-hidden="true" strokeWidth={1.8} />
                  {text.connectWith(wallet.name)}
                </CanvasButton>
              </li>
            ))}
          </ul>
          {missingWallet && (
            <Alert role="status" id="login-no-wallet" data-testid="login-no-wallet">
              <Wallet aria-hidden="true" />
              <AlertDescription className="text-foreground">
                <p className="m-0">{text.noWallet}</p>
                <p className="m-0 text-muted-foreground">{text.noWalletHelp}</p>
              </AlertDescription>
            </Alert>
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
                <CanvasButton
                  type="button"
                  variant="secondary"
                  size="sm"
                  className="mt-2"
                  data-testid="login-retry"
                  onClick={() => setState({ kind: 'idle' })}
                >
                  {text.tryAgain}
                </CanvasButton>
              </AlertDescription>
            </Alert>
          )}
          {/* BR4.2, NFR15.3: the two public legal pages of the app, opened without a session. 261216-web-canvas-fidelity
              U1 (BR1.8): inside the line of the acceptance of the board, only informative. */}
          <p
            className="m-0 text-center text-support text-muted-foreground"
            data-testid="login-acceptance"
          >
            {text.acceptance.before}
            <Link href="/termos" className={textLinkClasses} data-testid="login-terms-link">
              {text.termsLink}
            </Link>
            {text.acceptance.between}
            <Link href="/privacidade" className={textLinkClasses} data-testid="login-privacy-link">
              {text.privacyLink}
            </Link>
            {text.acceptance.after}
          </p>
        </CanvasCard>
      </main>
    </div>
  );
}
