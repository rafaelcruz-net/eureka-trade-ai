'use client';

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useRef,
  useState,
  type ReactNode,
} from 'react';
import { useQuietApi } from '@/lib/api/ApiProvider';
import { useSession } from '@/features/auth/SessionProvider';
import type { WalletPort } from '@/features/auth/wallets';
import {
  firstWallet,
  SignatureDialog,
  SigningBannerView,
  useSignature,
  type Signature,
} from '@/features/real/components/SigningBanner';
import type { SigningOutcome } from '@/features/real/components/SigningDialog';
import { useExitWalletReading, type ExitWallet } from '@/features/real/exits/useExitWallet';
import { useSaleSearch, type SaleSearch } from '@/features/real/exits/useSaleSearch';
import type { Proposal } from '@/features/real/hooks/useSigningSession';
import { isExitsOnly } from '@/features/standing/standing';

/** The sale is over with these: it is never offered again. After the others it still waits, and may be tried again. */
const OVER: readonly SigningOutcome[] = [
  'accepted',
  'expired',
  'refused',
  'rejectFailed',
  'notWaiting',
];

export interface Exits {
  wallet: ExitWallet;
  /** Forgets the wallet and reads it again ("Tentar de novo"). */
  reloadWallet(): void;
  sale: Proposal | null;
  search: SaleSearch;
  retrySearch(): void;
  signature: Signature;
}

interface ExitsContextValue extends Exits {
  /** A screen that shows the wallet or the sale is mounted; answers with how to leave. */
  watch(): () => void;
}

const ExitsContext = createContext<ExitsContextValue | null>(null);

/**
 * 261229-cadastro-usuario U5 (frontend-components.md; SD-5, PD-2, PD-3): one place, for every screen of who can only
 * leave, that keeps the bot wallet read once and the sale waiting for the signature, and opens the signing dialog of
 * today. With the app complete, without a session, or on a page that shows none of it (the documents) it reads nothing.
 */
export function SaleToSignProvider({
  children,
  pickWallet = firstWallet,
}: {
  children: ReactNode;
  pickWallet?: () => Promise<WalletPort | null>;
}) {
  const api = useQuietApi();
  const { standing, expire } = useSession();
  const scope = standing !== null && isExitsOnly(standing) ? standing.kind : null;
  const [watchers, setWatchers] = useState(0);
  const watch = useCallback(() => {
    setWatchers((count) => count + 1);
    return () => setWatchers((count) => count - 1);
  }, []);
  const wanted = scope !== null && watchers > 0;

  const { state: wallet, reload: reloadWallet } = useExitWalletReading(api, scope, wanted, expire);
  const signs =
    wallet.kind === 'failed' || (wallet.kind === 'ready' && wallet.wallet.mode === 'SIGNED');

  const [paused, setPaused] = useState(false);
  const {
    sale,
    search,
    end,
    drop,
    retry: retrySearch,
  } = useSaleSearch(api, { scope, active: wanted && signs, paused, onUnauthenticated: expire });

  const current = useRef<Proposal | null>(null);
  current.current = sale;
  const onFinished = useCallback(
    (result: SigningOutcome) => {
      if (current.current && OVER.includes(result)) {
        end(current.current.realOrderId);
      } else {
        drop();
      }
    },
    [end, drop],
  );
  const signature = useSignature({ proposal: sale, onFinished, pickWallet });
  useEffect(() => setPaused(signature.busy), [signature.busy]);

  // Rebuilt with every render on purpose: the countdown of the sale changes four times a second.
  const value = { wallet, reloadWallet, sale, search, retrySearch, signature, watch };
  return (
    <ExitsContext.Provider value={value}>
      {children}
      <SignatureDialog api={api} proposal={sale} signature={signature} />
    </ExitsContext.Provider>
  );
}

/** The wallet and the sale of who can only leave; the readings run while some screen uses this. */
export function useExits(): Exits {
  const exits = useContext(ExitsContext);
  if (!exits) {
    throw new Error('useExits must be used inside SaleToSignProvider');
  }
  const { watch } = exits;
  useEffect(() => watch(), [watch]);
  return exits;
}

/** The notice "Ordem para assinar" of today, only for sales, on every screen of the exits mode. */
export function SaleBanner() {
  const { sale, signature } = useExits();
  return <SigningBannerView proposal={sale} signature={signature} />;
}
