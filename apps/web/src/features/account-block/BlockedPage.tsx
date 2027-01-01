'use client';

import { useEffect, useRef } from 'react';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { accountBlockMessages } from '@/features/account-block/messages';
import { ExitPage } from '@/features/real/exits/ExitPage';
import { SupportContact } from '@/features/registration/SupportContact';
import { useSupportEmail } from '@/features/registration/useSupportEmail';

const text = accountBlockMessages;

/**
 * 261229-cadastro-usuario U7, `/conta-bloqueada` (BR7.1; US6.2, US6.3; board 10): the account is blocked, the withdrawal
 * goes on, how to talk to the support and everything the person can still do. The API never tells why, so neither does
 * this page. It never shows the form of the registration.
 */
export function BlockedPage() {
  const heading = useRef<HTMLHeadingElement>(null);
  const email = useSupportEmail();
  useEffect(() => heading.current?.focus(), []);

  return (
    <ExitPage titleId="account-blocked-title" title={text.title} headingRef={heading}>
      <p className="text-text-secondary">{text.intro}</p>
      <CanvasNotice data-testid="account-blocked-notice">
        <p>{text.exitsGoOn}</p>
      </CanvasNotice>
      <SupportContact email={email} label={text.support} />
    </ExitPage>
  );
}
