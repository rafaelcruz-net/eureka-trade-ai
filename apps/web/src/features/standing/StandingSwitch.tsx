'use client';

import { useEffect, type ReactNode } from 'react';
import { useRouter } from 'next/navigation';
import { useSession } from '@/features/auth/SessionProvider';
import { isExitsOnly, REGISTRATION_PATH } from '@/features/standing/standing';

/**
 * 261229-cadastro-usuario U5 (SD-3; NFR4.4): which screen a page shows. Only ONE of the two is ever mounted, so a
 * screen of today never makes a closed call for who can only leave.
 *
 * - App complete (active, new acceptance missing, no answer), and while the standing is being read: `full`, which shows
 *   its own loading of today and asks for nothing before the session is known.
 * - Only exits: `exits`, or the registration when the page has no screen for it.
 *
 * This piece only ever sends to `/cadastro`; only `/cadastro` sends to the dashboard, and only with the app complete.
 * The two sets never meet, so nobody goes back and forth.
 */
export function StandingSwitch({ full, exits }: { full: ReactNode; exits?: ReactNode }) {
  const { standing } = useSession();
  const router = useRouter();
  const exitsOnly = isExitsOnly(standing);
  const leaving = exitsOnly && exits === undefined;

  useEffect(() => {
    if (leaving) {
      router.replace(REGISTRATION_PATH);
    }
  }, [leaving, router]);

  return exitsOnly ? (exits ?? null) : full;
}
