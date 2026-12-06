'use client';

import { useEffect, useRef, type ReactNode, type RefObject } from 'react';
import { AlertDialog, AlertDialogContent, AlertDialogTitle } from '@/components/ui/alert-dialog';
import { Dialog, DialogContent, DialogTitle } from '@/components/ui/dialog';

/**
 * 261113-trading-real-bot U6 (U6-NFR6.2; interaction-spec.md): a modal dialog that traps the focus and closes with Esc.
 * The first focus goes to `initialFocus` (Cancelar in the money confirmation, "Assinar na carteira" in the signing
 * dialog) and returns to the element that opened it. Esc closes without effect.
 *
 * 261206-frontend-redesign U1 (contract C3; BR1.19, BR1.21): the same public props, title, role and data-testid; inside,
 * the Radix AlertDialog for `role="alertdialog"` and the Radix Dialog otherwise, in place of the native <dialog>. Their
 * scroll lock carries the nonce of the request (NonceProvider). As before, a click outside does not close it.
 */
export function ModalDialog({
  title,
  testId,
  role = 'dialog',
  onClose,
  initialFocus,
  returnFocusTo,
  children,
}: {
  title: string;
  testId: string;
  role?: 'dialog' | 'alertdialog';
  onClose: () => void;
  initialFocus?: RefObject<HTMLElement | null>;
  returnFocusTo?: HTMLElement | null;
  children: ReactNode;
}) {
  const closeRef = useRef(onClose);
  closeRef.current = onClose;

  // The screens unmount the dialog when it closes; the focus goes back at once, as before the redesign.
  useEffect(() => {
    const origin = returnFocusTo;
    return () => origin?.focus();
  }, [returnFocusTo]);

  const contentProps = {
    portal: false,
    'aria-modal': true as const,
    'aria-describedby': undefined,
    'data-testid': testId,
    onOpenAutoFocus: (event: Event) => {
      event.preventDefault();
      const content = event.currentTarget as HTMLElement | null;
      (initialFocus?.current ?? content)?.focus();
    },
    // The focus already went back on unmount (above); a later move would take it from where the screen put it.
    onCloseAutoFocus: (event: Event) => event.preventDefault(),
    onEscapeKeyDown: (event: KeyboardEvent) => {
      // The screen decides: a confirmation that is sending ignores the Esc.
      event.preventDefault();
      closeRef.current();
    },
    onPointerDownOutside: (event: Event) => event.preventDefault(),
    onInteractOutside: (event: Event) => event.preventDefault(),
  };

  if (role === 'alertdialog') {
    return (
      <AlertDialog open>
        <AlertDialogContent {...contentProps}>
          <AlertDialogTitle>{title}</AlertDialogTitle>
          {children}
        </AlertDialogContent>
      </AlertDialog>
    );
  }
  return (
    <Dialog open>
      <DialogContent {...contentProps}>
        <DialogTitle>{title}</DialogTitle>
        {children}
      </DialogContent>
    </Dialog>
  );
}
