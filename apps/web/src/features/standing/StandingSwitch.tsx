'use client';

import { useEffect, type ReactNode } from 'react';
import { useRouter } from 'next/navigation';
import { useSession } from '@/features/auth/SessionProvider';
import { exitHome, isExitsOnly } from '@/features/standing/standing';

/**
 * 261229-cadastro-usuario U5 (SD-3; NFR4.4): which screen a page shows. Only ONE of the two is ever mounted, so a
 * screen of today never makes a closed call for who can only leave.
 *
 * - App complete (active, new acceptance missing, no answer), and while the standing is being read: `full`, which shows
 *   its own loading of today and asks for nothing before the session is known.
 * - Only exits: `exits`, or the page that says why when this one has no screen for it: the registration or, U7, the
 *   block. Each of those two passes its own address in `ownPath`, and opens only for who belongs there.
 *
 * This piece only ever sends to the page of the standing; only those two pages send to the dashboard, and only with the
 * app complete. The sets never meet, so nobody goes back and forth.
 */
export function StandingSwitch({
  full,
  exits,
  ownPath,
}: {
  full: ReactNode;
  exits?: ReactNode;
  ownPath?: string;
}) {
  const { standing } = useSession();
  const router = useRouter();
  const exitsOnly = isExitsOnly(standing);
  const home = exitHome(standing);
  const leaving = exitsOnly && (exits === undefined || (ownPath !== undefined && ownPath !== home));

  useEffect(() => {
    if (leaving) {
      router.replace(home);
    }
  }, [home, leaving, router]);

  if (leaving) {
    return null;
  }
  return exitsOnly ? exits : full;
}
