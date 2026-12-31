'use client';

import Link from 'next/link';
import { TriangleAlert } from 'lucide-react';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { useSession } from '@/features/auth/SessionProvider';
import { standingMessages } from '@/features/standing/messages';
import { REGISTRATION_PATH } from '@/features/standing/standing';

const text = standingMessages.band;

/**
 * 261229-cadastro-usuario U5 (boards 11 and 19 to 21): the band of the screens of who can only leave: why, what this
 * screen still does (`sentence`) and the way to the list of everything available.
 */
export function ExitOnlyNotice({ sentence }: { sentence: string }) {
  const { standing } = useSession();
  const reason =
    standing?.kind === 'pending'
      ? text.pending
      : standing?.kind === 'refused'
        ? text.refused
        : text.other;
  return (
    <CanvasNotice variant="warning" icon={TriangleAlert} role="note" data-testid="exit-only-notice">
      <p className="font-semibold">{reason}</p>
      <p>
        {sentence}{' '}
        <Link
          href={REGISTRATION_PATH}
          className="font-semibold text-warning underline"
          data-testid="exit-only-link"
        >
          {text.link}
        </Link>
      </p>
    </CanvasNotice>
  );
}
