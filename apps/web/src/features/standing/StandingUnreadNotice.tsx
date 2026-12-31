'use client';

import Link from 'next/link';
import { useState } from 'react';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { useSession } from '@/features/auth/SessionProvider';
import { standingMessages } from '@/features/standing/messages';

const text = standingMessages.unread;

/**
 * 261229-cadastro-usuario U5 (F8): the standing could not be read, so the app stays complete and says so in today's
 * frame, with the withdrawal at hand. Nothing with any other standing.
 */
export function StandingUnreadNotice() {
  const { standing, refreshStanding } = useSession();
  const [reading, setReading] = useState(false);
  if (standing?.kind !== 'unread') {
    return null;
  }

  async function retry() {
    setReading(true);
    await refreshStanding();
    setReading(false);
  }

  const button = canvasButtonVariants({ variant: 'secondary', size: 'sm' });
  return (
    <div className="px-4 pt-4 md:px-8">
      <CanvasNotice variant="warning" role="status" data-testid="standing-unread">
        <p>{text.body}</p>
        <p className="mt-2 flex flex-wrap gap-2">
          <Link
            href="/real/deposito-saque"
            className={button}
            data-testid="standing-unread-withdraw"
          >
            {text.withdraw}
          </Link>
          <button
            type="button"
            className={button}
            disabled={reading}
            onClick={() => void retry()}
            data-testid="standing-unread-retry"
          >
            {reading ? text.retrying : text.retry}
          </button>
        </p>
      </CanvasNotice>
    </div>
  );
}
