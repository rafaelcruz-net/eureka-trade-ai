'use client';

import { navMessages } from '@/features/dashboard/messages';
import { resetSessionAccountCache, useSessionAccount } from '@/components/shell/session-account';

/**
 * The abbreviated wallet of the shell (BR6.4, NFR7.1): only `walletAddressMasked` of C3 (4 first and 4 last
 * characters), read ONCE per session and kept in memory (session-account.ts, shared with the footer); the full address
 * never reaches this component. A failed read shows "Carteira" without an address (the Account screen shows its own
 * error).
 */

/** Forgets the masked wallet of the session (sign-out; tests). */
export function resetWalletCache(): void {
  resetSessionAccountCache();
}

/**
 * 261206-frontend-redesign U1 (BR1.4, BR1.12): the same badge with the new look, in JetBrains Mono because it shows an
 * address; still display only, without a menu or a focus stop.
 */
export function WalletBadge() {
  const account = useSessionAccount();
  return (
    <span
      className="app-wallet inline-flex h-8 items-center rounded-md border border-border bg-card px-3 font-mono text-xs text-foreground"
      data-testid="app-wallet-badge"
    >
      {account ? navMessages.walletLabel(account.walletMasked) : navMessages.wallet}
    </span>
  );
}
