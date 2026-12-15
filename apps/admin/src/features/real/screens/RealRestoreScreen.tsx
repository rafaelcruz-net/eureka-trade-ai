'use client';

import { useRef, useState } from 'react';
import { bodyText, mutedText, noticeClasses } from '@/components/screen-classes';
import { Button } from '@/components/ui/button';
import { CardSection } from '@/components/ui/card';
import { useApi } from '@/lib/api/ApiProvider';
import { useAdminAction } from '@/features/real/hooks/useAdminAction';
import { adminRealMessages as text } from '@/features/real/messages';
import { AdminActionDialog } from '@/features/real/components/AdminActionDialog';
import { RealSection } from '@/features/real/components/RealSection';

const copy = text.restore;

/**
 * 261113-trading-real-bot U6, A1 `/real/restauracao` (BR9.2, BR9.3; F6 step 4): the confirmation of the restore with
 * the reason. `409 RESTORE_NOT_CLEAN` says wallets are not clean yet (the contract names no wallet: the divergences show
 * them); `404` says there is no restore pending.
 */
export function RealRestoreScreen() {
  const api = useApi();
  const [open, setOpen] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const opener = useRef<HTMLButtonElement>(null);
  const confirm = useAdminAction(
    (body: { reason: string }, key: string) => api.confirmRealRestore(body, key),
    api.newKey,
  );
  const missing = confirm.state.kind === 'error' && confirm.state.error.code === 'NOT_FOUND';

  return (
    <RealSection title={copy.title} testId="admin-real-restore">
      {/* 261213-canvas-fidelity U5 (BR10.8; artboard AdminRealRestaurar): the section "Restauração" with the explanation
          and the effect of the confirmation also on the screen; no read on opening. */}
      <CardSection aria-label={text.sections.restore} className="max-w-2xl">
        <p className={bodyText}>{copy.intro}</p>
        <p className={mutedText}>{copy.effect}</p>
        <Button
          ref={opener}
          type="button"
          className="w-fit"
          onClick={() => setOpen(true)}
          data-testid="admin-real-restore-confirm"
        >
          {copy.confirm}
        </Button>
        {notice && (
          <p role="status" className={noticeClasses()} data-testid="admin-real-restore-notice">
            {notice}
          </p>
        )}
      </CardSection>
      {open && (
        <AdminActionDialog
          title={copy.confirmTitle}
          effect={missing ? copy.none : copy.effect}
          testId="admin-real-restore-dialog"
          state={confirm.state}
          returnFocusTo={opener.current}
          onClose={() => {
            confirm.reset();
            setOpen(false);
          }}
          onSubmit={(reason) =>
            void confirm.submit({ reason }).then((result) => {
              if (result) {
                setOpen(false);
                setNotice(copy.done);
              }
            })
          }
        />
      )}
    </RealSection>
  );
}
