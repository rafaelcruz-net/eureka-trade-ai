'use client';

import { setNonce } from 'get-nonce';
import { createContext, useContext, useEffect, type ReactNode } from 'react';

/**
 * 261206-frontend-redesign U1 (contract C5; BR1.19; NFR3.2, NFR3.3): the CSP of the app only accepts a <style> that
 * carries the nonce of the request. The scroll lock of the Radix Dialog, AlertDialog and Sheet injects one <style> and
 * reads its nonce from `get-nonce`; this provider registers the nonce there ONCE, in an effect (so only in the browser,
 * never while the server renders), before any of those components opens, and offers it through useNonce() to the
 * components that take a `nonce` property. A missing nonce does nothing and never throws. The nonce is public (it goes
 * in the HTML of every response): it is never logged nor stored.
 */
const NonceContext = createContext<string | undefined>(undefined);

export function NonceProvider({ nonce, children }: { nonce: string | null; children: ReactNode }) {
  useEffect(() => {
    if (nonce) {
      setNonce(nonce);
    }
  }, [nonce]);

  return <NonceContext.Provider value={nonce ?? undefined}>{children}</NonceContext.Provider>;
}

/** The nonce of the request, for a Radix component that takes a `nonce` property; undefined without one. */
export function useNonce(): string | undefined {
  return useContext(NonceContext);
}
