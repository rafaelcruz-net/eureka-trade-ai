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
 *
 * 261210-restyle-v2 U1 (BR5.1): the chip of the canvas (a neutral pill, the address in the secondary text color).
 */
export function WalletBadge() {
  const account = useSessionAccount();
  return (
    <span
      className="app-wallet inline-flex min-h-10 items-center rounded-full bg-secondary px-3.5 font-mono text-[0.8125rem] text-text-secondary"
      data-testid="app-wallet-badge"
    >
      {account ? navMessages.walletLabel(account.walletMasked) : navMessages.wallet}
    </span>
  );
}
