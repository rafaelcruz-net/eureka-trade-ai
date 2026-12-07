'use client';

import { useEffect, useState } from 'react';
import {
  bodyText,
  fieldErrorText,
  mutedText,
  noticeClasses,
  pageTitleClasses,
} from '@/components/screen-classes';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { useApi } from '@/lib/api/ApiProvider';
import { messages } from '@/lib/i18n/messages';
import { useSession } from '@/features/auth/AdminSessionProvider';
import { outcomeOf, signInAsAdministrator } from '@/features/auth/sign-in';
import { watchWallets, type WalletPort } from '@/features/auth/wallets';

const text = messages.signIn;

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
    <main
      id="conteudo"
      className="flex min-h-screen items-start justify-center px-4 py-10 md:items-center"
      data-testid="admin-sign-in"
    >
      <Card className="w-full max-w-md">
        <h1 className={pageTitleClasses}>{text.title}</h1>
        <p className={bodyText}>{text.intro}</p>
        <p className={noticeClasses('warning')}>{text.neverAskSecret}</p>
        {wallets.length === 0 ? (
          <p className={mutedText} data-testid="admin-sign-in-no-wallet">
            {text.noWallet}
          </p>
        ) : (
          <ul className="m-0 grid list-none gap-2 p-0">
            {wallets.map((wallet) => (
              <li key={wallet.name}>
                <Button
                  type="button"
                  className="w-full"
                  disabled={busy}
                  data-testid={`admin-sign-in-connect-${wallet.provider.toLowerCase()}`}
                  onClick={() => void enter(wallet)}
                >
                  {text.connectWith(wallet.name)}
                </Button>
              </li>
            ))}
          </ul>
        )}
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
  );
}
