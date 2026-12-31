'use client';

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from 'react';
import { useApi, useQuietApi } from '@/lib/api/ApiProvider';
import type { GuestSession } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { ACTIVE, type Standing } from '@/features/standing/standing';
import { createStandingTracker, type StandingTracker } from '@/features/standing/standing-tracker';

export type SessionStatus = 'checking' | 'authenticated' | 'anonymous' | 'expired';

interface SessionContextValue {
  /** `checking` until the session is known and, with a session, until the standing of the account arrives (F1). */
  status: SessionStatus;
  /**
   * 261229-cadastro-usuario U5 (F1 item 6): there is a session, whether or not its standing arrived. For the screens
   * that do not wait for the standing (the new acceptance and the public documents).
   */
  signedIn: boolean;
  /** 261229-cadastro-usuario U5 (SD-1): the standing of the account; null without a session or before the answer. */
  standing: Standing | null;
  /** Reads the standing again; `fresh` abandons a reading in progress (after an acceptance). */
  refreshStanding(options?: { fresh?: boolean }): Promise<Standing | null>;
  /** The standing the answer of the registration itself gives; a new reading confirms it (F3 item 4). */
  reportStanding(standing: Standing): void;
  signIn(session: GuestSession): void;
  signOut(): Promise<void>;
  /** Called when an authenticated call answers 401: the token is dropped and the person must sign in again. */
  expire(): void;
}

const SessionContext = createContext<SessionContextValue | null>(null);

/**
 * Keeps the access token only in memory. On load (or reload) it renews the session once through the HttpOnly
 * refresh cookie (F2); a failed renewal leaves the person anonymous.
 *
 * 261229-cadastro-usuario U5 (F1, SD-1, PD-1): with `readStanding` (the root layout) it also reads the standing of the
 * account, once per session, in memory only. Without it (a screen alone in a test) the account counts as active.
 */
export function SessionProvider({
  children,
  readStanding = false,
}: {
  children: ReactNode;
  readStanding?: boolean;
}) {
  const api = useApi();
  const quietApi = useQuietApi();
  const [session, setSession] = useState<SessionStatus>(
    tokenStore.get() ? 'authenticated' : 'checking',
  );
  const [standing, setStanding] = useState<Standing | null>(readStanding ? null : ACTIVE);
  const renewed = useRef(false);
  const tracker = useRef<StandingTracker | null>(null);

  const expire = useCallback(() => {
    tokenStore.clear();
    tracker.current?.close();
    setSession('expired');
  }, []);

  useEffect(() => {
    if (!readStanding) {
      return undefined;
    }
    // The API without the handlers: the reading itself never sends the person anywhere (F1 item 4).
    const current = createStandingTracker({
      read: () => quietApi.getAccountStanding(),
      onChange: setStanding,
      onUnauthenticated: expire,
    });
    tracker.current = current;
    // F9, SD-2: one place for the refusals of every screen, on both instances of the API (a double serves as both).
    const unregister = [api, quietApi].map((instance) =>
      instance.setStandingRefusalHandler(() => current.refused()),
    );
    if (tokenStore.get()) {
      current.open();
    }
    return () => {
      unregister.forEach((remove) => remove());
      current.close();
      tracker.current = null;
    };
  }, [api, quietApi, readStanding, expire]);

  useEffect(() => {
    if (renewed.current || tokenStore.get()) {
      return;
    }
    renewed.current = true;
    api.refreshSession().then(
      (renewal) => {
        tokenStore.set(renewal.accessToken);
        tracker.current?.open();
        setSession('authenticated');
      },
      () => setSession('anonymous'),
    );
  }, [api]);

  const signIn = useCallback((opened: GuestSession) => {
    tokenStore.set(opened.accessToken);
    tracker.current?.open();
    setSession('authenticated');
  }, []);

  const signOut = useCallback(async () => {
    try {
      await api.logout();
    } catch (failure) {
      // The local token is dropped anyway; the server session expires on its own deadlines.
      console.warn('Logout request failed', failure instanceof Error ? failure.name : 'unknown');
    } finally {
      tokenStore.clear();
      tracker.current?.close();
      setSession('anonymous');
    }
  }, [api]);

  const refreshStanding = useCallback(
    (options?: { fresh?: boolean }) =>
      tracker.current?.refresh(options) ?? Promise.resolve<Standing | null>(ACTIVE),
    [],
  );
  const reportStanding = useCallback((next: Standing) => tracker.current?.report(next), []);

  const signedIn = session === 'authenticated';
  const status: SessionStatus = signedIn && standing === null ? 'checking' : session;
  const shown = signedIn ? standing : null;
  const value = useMemo(
    () => ({
      status,
      signedIn,
      standing: shown,
      refreshStanding,
      reportStanding,
      signIn,
      signOut,
      expire,
    }),
    [status, signedIn, shown, refreshStanding, reportStanding, signIn, signOut, expire],
  );
  return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>;
}

export function useSession(): SessionContextValue {
  const session = useContext(SessionContext);
  if (!session) {
    throw new Error('useSession must be used inside SessionProvider');
  }
  return session;
}
