'use client';

import { ShieldCheck } from 'lucide-react';
import { useEffect, useState } from 'react';
import { bodyText, fieldErrorText, mutedText, pageTitleClasses } from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { useApi } from '@/lib/api/ApiProvider';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import { useSession } from '@/features/auth/AdminSessionProvider';
import { outcomeOf, signInAsAdministrator } from '@/features/auth/sign-in';
import { watchWallets, type WalletPort, type WalletProvider } from '@/features/auth/wallets';
import { AdminEntryHeader } from '@/features/layout/AdminEntryHeader';

const text = messages.signIn;

/** 261213-canvas-fidelity U5 (BR2.3; artboard AdminEntrar): the two entry buttons, always in this order. */
export const ENTRY_WALLETS = ['PHANTOM', 'SOLFLARE'] as const satisfies readonly WalletProvider[];

type WalletsSource = (onChange: (wallets: WalletPort[]) => void) => () => void;

/**
 * The administrator entry screen (F1; BR1.1, BR1.2, BR7.4): one button per compatible wallet; signing shows a waiting
 * state; a 403 shows "Acesso restrito" (the same answer for a wallet outside the list and a guest wallet); 401 and 429
 * show their reason. The app never asks for a secret phrase or a key.
 */
export function AdminSignIn({ walletsSource = watchWallets }: { walletsSource?: WalletsSource }) {
  const api = useApi();
  const session = useSession();
  const [wallets, setWallets] = useState<WalletPort[]>([]);
  const [busy, setBusy] = useState(false);
  const [reason, setReason] = useState<string | null>(null);
  // 261213-canvas-fidelity U5 (BR2.3): the wallet of the button clicked without it in this browser; no call follows.
  const [missing, setMissing] = useState<WalletProvider | null>(null);

  useEffect(() => walletsSource(setWallets), [walletsSource]);

  async function enter(wallet: WalletPort) {
    setBusy(true);
    setReason(null);
    try {
      session.signedIn(await signInAsAdministrator(wallet, api));
    } catch (failure) {
      const outcome = outcomeOf(failure);
      if (outcome === 'RESTRICTED') {
        session.restrict();
        return;
      }
      setReason(text.rejected[outcome] ?? text.rejected.GENERIC ?? '');
    } finally {
      setBusy(false);
    }
  }

  return (
    // 261206-frontend-redesign U4 (BR4.8): the same entry, texts and test ids, in a centered Card of the theme.
    // 261210-restyle-v2 U4 (BR4.4, BR5.1; artboard AdminEntrar; Q4): the header with the brand and "Tema escuro" above
    // the central card of 24 px of radius, the "Administração" chip on top of the card and the wallet buttons of 52 px
    // in the graphite brand; the h1, the texts and the test ids stay those of today.
    // 261213-canvas-fidelity U5 (Q2, Q3 B; BR2.1 to BR2.4): the opening and the warning of the artboard, the warning
    // with the ShieldCheck icon; always the two buttons, Phantom then Solflare: a wallet of this browser enters as
    // today, a missing one only shows the notice (no call) and is described by it.
    <div className="flex min-h-screen flex-col">
      <AdminEntryHeader />
      <main
        id="conteudo"
        className="flex flex-1 items-start justify-center px-4 pt-6 pb-16 md:items-center md:px-6"
        data-testid="admin-sign-in"
      >
        <Card className="w-full max-w-[27.5rem] gap-5 rounded-xl p-6 md:p-9">
          <Badge variant="neutral" className="self-start">
            {messages.app.area}
          </Badge>
          <h1 className={pageTitleClasses}>{text.title}</h1>
          <p className={cn(bodyText, 'text-text-secondary')}>{text.intro}</p>
          <p className={cn(bodyText, 'flex items-start gap-2 text-text-secondary')}>
            <ShieldCheck aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
            <span>{text.neverAskSecret}</span>
          </p>
          <ul className="m-0 grid list-none gap-3 p-0">
            {ENTRY_WALLETS.map((provider) => {
              const wallet = wallets.find((candidate) => candidate.provider === provider);
              return (
                <li key={provider}>
                  <Button
                    type="button"
                    size="lg"
                    className="w-full rounded-full"
                    disabled={busy}
                    aria-describedby={
                      !wallet && missing === provider ? 'admin-sign-in-no-wallet' : undefined
                    }
                    data-testid={`admin-sign-in-connect-${provider.toLowerCase()}`}
                    onClick={() => (wallet ? void enter(wallet) : setMissing(provider))}
                  >
                    {text.connectWith(wallet?.name ?? text.walletNames[provider])}
                  </Button>
                </li>
              );
            })}
          </ul>
          {wallets.length === 0 ||
          (missing !== null && !wallets.some((wallet) => wallet.provider === missing)) ? (
            <p
              role="status"
              id="admin-sign-in-no-wallet"
              className={mutedText}
              data-testid="admin-sign-in-no-wallet"
            >
              {text.noWallet}
            </p>
          ) : null}
          {busy ? (
            <p role="status" className={mutedText} data-testid="admin-sign-in-signing">
              {text.signing}
            </p>
          ) : null}
          {reason ? (
            <p role="alert" className={fieldErrorText} data-testid="admin-sign-in-error">
              {reason}
            </p>
          ) : null}
        </Card>
      </main>
    </div>
  );
}
