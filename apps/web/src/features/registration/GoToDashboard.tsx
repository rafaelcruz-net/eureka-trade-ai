'use client';

import { useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { HOME } from '@/features/auth/origin';
import { useRequireSession } from '@/features/auth/useRequireSession';
import { registrationMessages } from '@/features/registration/messages';
import { REGISTRATION_PATH } from '@/features/standing/standing';

/**
 * 261229-cadastro-usuario U5 (F3 item 1, SD-3): `/cadastro` with nothing to complete. It waits for the standing, then
 * goes to the dashboard; without a session it goes to the entry, as every other screen. U7: also `/conta-bloqueada`
 * without a block.
 */
export function GoToDashboard({ from = REGISTRATION_PATH }: { from?: string }) {
  const status = useRequireSession(from);
  const router = useRouter();
  useEffect(() => {
    if (status === 'authenticated') {
      router.replace(HOME);
    }
  }, [router, status]);
  return (
    <p role="status" className="my-0 p-6 text-sm" data-testid="registration-loading">
      {registrationMessages.existing.loading}
    </p>
  );
}
