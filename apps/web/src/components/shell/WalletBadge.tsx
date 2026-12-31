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
 *
 * 261216-web-canvas-fidelity U1 (BR1.7; WebTop): 8 px 14 px, mono 13 px, without the minimum height of 40 px.
 */
export function WalletBadge() {
  const account = useSessionAccount();
  return <WalletChip masked={account ? account.walletMasked : null} />;
}

/** 261229-cadastro-usuario U5: the chip alone, for the frame that must not read the data of the account. */
export function WalletChip({ masked }: { masked: string | null }) {
  return (
    <span
      className="app-wallet inline-flex items-center rounded-full bg-secondary px-3.5 py-2 font-mono text-support text-text-secondary"
      data-testid="app-wallet-badge"
    >
      {masked !== null ? navMessages.walletLabel(masked) : navMessages.wallet}
    </span>
  );
}
