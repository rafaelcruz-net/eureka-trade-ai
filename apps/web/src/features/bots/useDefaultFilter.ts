'use client';

import { useCallback, useEffect, useState } from 'react';
import { useApi } from '@/lib/api/ApiProvider';
import type { DefaultFilter } from '@/lib/api/guest-api';
import { useSession } from '@/features/auth/SessionProvider';
import { isUnauthenticated } from '@/features/bots/errors';

/** 261201-bot-delete-discovery U1 (BR5.3): loading, error and ready are distinct states of the screen. */
export type FilterLoad =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'ready'; filter: DefaultFilter };

/**
 * 261201-bot-delete-discovery U1 (C1, BR1.5): the default filter in force, read when `enabled` (only a screen that
 * shows the discovery needs it); `retry` reads it again after an error. A 401 ends the session as everywhere.
 */
export function useDefaultFilter(enabled: boolean): { load: FilterLoad; retry: () => void } {
  const api = useApi();
  const { expire } = useSession();
  const [load, setLoad] = useState<FilterLoad>({ kind: 'loading' });

  const fetchFilter = useCallback(async () => {
    setLoad({ kind: 'loading' });
    try {
      setLoad({ kind: 'ready', filter: await api.getDefaultFilter() });
    } catch (failure) {
      if (isUnauthenticated(failure)) {
        expire();
        return;
      }
      setLoad({ kind: 'error' });
    }
  }, [api, expire]);

  useEffect(() => {
    if (enabled) {
      void fetchFilter();
    }
  }, [enabled, fetchFilter]);

  return { load, retry: () => void fetchFilter() };
}
