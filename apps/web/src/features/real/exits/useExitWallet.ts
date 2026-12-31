'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import type { GuestApi } from '@/lib/api/guest-api';
import { toBotWallet, toRealError, type BotWallet } from '@/features/real/api';

/**
 * 261229-cadastro-usuario U5 (SD-5): what the app knows of the bot wallet of who can only leave. `none` ONLY when the
 * API answered 404; any other failure is `failed` and never hides the withdrawal.
 */
export type ExitWallet =
  | { kind: 'loading' }
  | { kind: 'ready'; wallet: BotWallet }
  | { kind: 'none' }
  | { kind: 'failed' };

const LOADING: ExitWallet = { kind: 'loading' };

/**
 * PD-2: the ONE reading of the bot wallet of the exits mode, in memory only, shared by the menu, the top, the band, the
 * notice of the sale and the list. `scope` is the standing it belongs to: with another scope (sign-out, another
 * standing) the wallet is forgotten, and an answer that arrives late is thrown away by its number.
 */
export function useExitWalletReading(
  api: GuestApi,
  scope: string | null,
  wanted: boolean,
  onUnauthenticated: () => void,
): { state: ExitWallet; reload(): void } {
  const [known, setKnown] = useState<{ scope: string; state: ExitWallet } | null>(null);
  const [attempt, setAttempt] = useState(0);
  const generation = useRef(0);
  const readFor = useRef<string | null>(null);

  useEffect(() => {
    if (scope === null) {
      // Signed out, or the app is complete again: nothing is kept and no answer in progress counts.
      generation.current += 1;
      readFor.current = null;
      setKnown(null);
      return;
    }
    const key = `${scope}#${attempt}`;
    if (!wanted || readFor.current === key) {
      return;
    }
    readFor.current = key;
    const mine = ++generation.current;
    const settle = (state: ExitWallet) => {
      if (mine === generation.current) {
        setKnown({ scope, state });
      }
    };
    settle(LOADING);
    api
      .getBotWallet()
      .then((dto) => settle({ kind: 'ready', wallet: toBotWallet(dto) }))
      .catch((failure: unknown) => {
        const { status } = toRealError(failure);
        if (status === 401 && mine === generation.current) {
          onUnauthenticated();
        }
        settle({ kind: status === 404 ? 'none' : 'failed' });
      });
  }, [api, scope, wanted, attempt, onUnauthenticated]);

  useEffect(
    () => () => {
      generation.current += 1;
      readFor.current = null;
    },
    [],
  );

  const reload = useCallback(() => setAttempt((count) => count + 1), []);
  return { state: known !== null && known.scope === scope ? known.state : LOADING, reload };
}
