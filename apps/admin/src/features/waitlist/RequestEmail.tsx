'use client';

import { useState } from 'react';
import { actionsClasses, mutedText } from '@/components/screen-classes';
import { Button } from '@/components/ui/button';
import { visibleText } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';

const text = messages.waitlist;

/** The e-mail of the request as text, with "Copiar e-mail", which copies the stored value (BR1.5, BR2.6). */
export function RequestEmail({ label, email }: { label: string; email: string }) {
  const [copied, setCopied] = useState<string | null>(null);

  async function copy() {
    try {
      await navigator.clipboard.writeText(email);
      setCopied(text.emailCopied);
    } catch {
      setCopied(text.emailCopyFailed);
    }
  }

  return (
    <div className="grid min-w-0 gap-1.5">
      <div className={actionsClasses}>
        <p className="my-0 min-w-0 text-sm leading-6">
          {label} <strong data-testid="waitlist-dialog-email">{visibleText(email)}</strong>
        </p>
        <Button
          type="button"
          variant="outline"
          size="sm"
          data-testid="waitlist-copy-email"
          onClick={() => void copy()}
        >
          {text.copyEmail}
        </Button>
      </div>
      <p role="status" className={mutedText} data-testid="waitlist-email-copied">
        {copied}
      </p>
    </div>
  );
}
