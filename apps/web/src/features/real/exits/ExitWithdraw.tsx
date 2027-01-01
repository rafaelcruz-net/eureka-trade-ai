'use client';

import { useCallback, useEffect, useMemo, useRef } from 'react';
import { useRouter } from 'next/navigation';
import { ExitShell } from '@/components/shell/ExitShell';
import { useSession } from '@/features/auth/SessionProvider';
import { realCall, realReads, type BotWallet } from '@/features/real/api';
import { RealBadge } from '@/features/real/components/RealBadge';
import { RealErrorNotice } from '@/features/real/components/RealErrorNotice';
import { WithdrawCard, WithdrawPauseNotice } from '@/features/real/components/WithdrawCard';
import { exitMessages } from '@/features/real/exits/messages';
import { useLoad } from '@/features/real/hooks/useLoad';
import { realMessages } from '@/features/real/messages';
import { exitHome } from '@/features/standing/standing';
import { useQuietApi } from '@/lib/api/ApiProvider';
import { formatDecimal } from '@/lib/format/format';

const text = exitMessages.withdraw;

/**
 * 261229-cadastro-usuario U5, screen 20 (F7 item 1; US3.2, US3.3; NFR5.3): the withdrawal of who can only leave: the
 * card "Sacar" of today, without the deposit. It needs only the bot wallet and the withdrawals, so it works with the
 * REAL off, with the kill switch and in any standing. What "Vender tudo e sacar" could not sell comes from the
 * positions, because the P&L is closed. Without a bot wallet there is nothing to withdraw: back to the list.
 */
export function ExitWithdraw({ newKey }: { newKey?: () => string }) {
  const api = useQuietApi();
  const { expire, standing } = useSession();
  const router = useRouter();
  const reads = useMemo(() => realReads(api), [api]);
  const { load, reload } = useLoad(reads.wallet);
  // After a withdrawal the wallet is read again with the screen still standing, so the result stays on it.
  const last = useRef<BotWallet | null>(null);
  if (load.kind === 'ready') {
    last.current = load.data;
  }
  const status = load.kind === 'error' ? load.error.status : null;
  useEffect(() => {
    if (status === 401) {
      expire();
    } else if (status === 404) {
      router.replace(exitHome(standing));
    }
  }, [status, expire, router, standing]);

  const readRemaining = useCallback(
    async () =>
      (await realCall(() => api.listRealPositions())).items.map(({ mint, quantity }) => ({
        mint,
        amount: formatDecimal(quantity),
      })),
    [api],
  );

  const wallet = load.kind === 'ready' ? load.data : last.current;
  return (
    <ExitShell
      current="withdraw"
      titleId="exit-withdraw-title"
      title={text.title}
      titleTag={<RealBadge testId="exit-withdraw-title-badge" />}
      sentence={text.sentence}
    >
      {load.kind === 'error' && status !== 404 && (
        <RealErrorNotice error={load.error} onRetry={reload} testId="real-wallet-error" />
      )}
      {load.kind === 'loading' && wallet === null && (
        <p role="status" className="my-0" data-testid="real-loading">
          {realMessages.loading}
        </p>
      )}
      {wallet !== null && status !== 404 && (
        <>
          <WithdrawPauseNotice reason={wallet.pausedReason} />
          <WithdrawCard
            wallet={wallet}
            api={api}
            reads={reads}
            reloadWallet={reload}
            readRemaining={readRemaining}
            newKey={newKey}
          />
        </>
      )}
    </ExitShell>
  );
}
