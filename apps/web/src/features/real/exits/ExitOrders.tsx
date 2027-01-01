'use client';

import { useEffect, useMemo } from 'react';
import { useRouter, useSearchParams } from 'next/navigation';
import { ExitShell } from '@/components/shell/ExitShell';
import { useSession } from '@/features/auth/SessionProvider';
import { realReads } from '@/features/real/api';
import { ConditionalsTab } from '@/features/real/components/ConditionalsTab';
import { RealBadge } from '@/features/real/components/RealBadge';
import { CONDITIONALS_TAB } from '@/features/real/exits/ExitActions';
import { exitMessages } from '@/features/real/exits/messages';
import { useExits } from '@/features/real/exits/SaleToSignProvider';
import { OrdersList, OrdersTabs } from '@/features/real/screens/OrdersScreen';
import { exitHome } from '@/features/standing/standing';
import { useQuietApi } from '@/lib/api/ApiProvider';

const text = exitMessages.orders;

/**
 * 261229-cadastro-usuario U5, screen 21 (F7 item 2; US3.2; NFR5.3, NFR5.6): the orders and the automatic exits of who
 * can only leave: the tabs of today, without the fiscal export. `?aba=condicionais` opens the second one; any other
 * value is ignored. The bot wallet says only the network of the explorer link, so an unreadable wallet does not take
 * the lists down; without a wallet there is nothing here: back to the list.
 */
export function ExitOrders({ timeZone, newKey }: { timeZone?: string; newKey?: () => string }) {
  const api = useQuietApi();
  const router = useRouter();
  const params = useSearchParams();
  const { standing } = useSession();
  const { wallet } = useExits();
  const reads = useMemo(() => realReads(api), [api]);
  const missing = wallet.kind === 'none';
  useEffect(() => {
    if (missing) {
      router.replace(exitHome(standing));
    }
  }, [missing, router, standing]);

  return (
    <ExitShell
      current="orders"
      titleId="exit-orders-title"
      title={text.title}
      titleTag={<RealBadge testId="exit-orders-title-badge" />}
      sentence={text.sentence}
    >
      {!missing && (
        <OrdersTabs
          initialTab={params.get('aba') === CONDITIONALS_TAB ? 'conditionals' : 'orders'}
          orders={
            <OrdersList
              reads={reads}
              network={wallet.kind === 'ready' ? wallet.wallet.network : ''}
              timeZone={timeZone}
            />
          }
          conditionals={
            <ConditionalsTab api={api} timeZone={timeZone} newKey={newKey} followCancelling />
          }
        />
      )}
    </ExitShell>
  );
}
