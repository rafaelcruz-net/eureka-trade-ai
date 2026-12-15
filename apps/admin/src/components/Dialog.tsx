'use client';

import { useEffect, type ReactNode } from 'react';
import { Dialog as DialogRoot, DialogContent, DialogTitle } from '@/components/ui/dialog';

/**
 * Modal dialog of the administrator app (frontend-components.md "Acessibilidade"): the focus enters the dialog and
 * stays inside it (Tab and Shift+Tab cycle), Esc closes it without effect, and the focus returns to the element that
 * opened it.
 *
 * 261206-frontend-redesign U4 (BR4.9, decision Q1 of the functional design): the same public props, title, role and
 * data-testid, with the Radix Dialog inside, as the Dialog of the bot screens of apps/web. The title is the accessible
 * name (DialogTitle, linked by aria-labelledby). As before, a click outside does not close it, so what was typed in the
 * invitation or the anonymization is never lost: only Esc and the buttons of the screen close it. The admin needs no
 * nonce for the scroll lock of Radix: its CSP accepts inline style (BR4.6).
 */
export function Dialog({
  title,
  testId,
  onClose,
  returnFocusTo,
  describedBy,
  children,
}: {
  title: string;
  testId: string;
  onClose: () => void;
  returnFocusTo?: HTMLElement | null;
  /**
   * 261213-canvas-fidelity U5 (NFR15.7): optional id of the element that describes the dialog (the sentence of the
   * anonymization), written in `aria-describedby` of the content. Without it the attribute stays absent.
   */
  describedBy?: string;
  children: ReactNode;
}) {
  // The screens unmount the dialog when it closes; the focus goes back at once, as before the redesign.
  useEffect(() => {
    const origin = returnFocusTo;
    return () => origin?.focus();
  }, [returnFocusTo]);

  return (
    <DialogRoot
      open
      onOpenChange={(open) => {
        if (!open) {
          onClose();
        }
      }}
    >
      <DialogContent
        portal={false}
        aria-modal="true"
        aria-describedby={describedBy}
        data-testid={testId}
        onOpenAutoFocus={(event) => {
          // The first control of the dialog, links included (Radix skips links by default).
          event.preventDefault();
          const content = event.currentTarget as HTMLElement | null;
          const first = focusables(content)[0];
          (first ?? content)?.focus();
        }}
        // The focus already went back on unmount (above); a later move would take it from where the screen put it.
        onCloseAutoFocus={(event) => event.preventDefault()}
        onPointerDownOutside={(event) => event.preventDefault()}
        onInteractOutside={(event) => event.preventDefault()}
      >
        <DialogTitle>{title}</DialogTitle>
        {children}
      </DialogContent>
    </DialogRoot>
  );
}

function focusables(root: HTMLElement | null): HTMLElement[] {
  if (!root) {
    return [];
  }
  return Array.from(
    root.querySelectorAll<HTMLElement>(
      'textarea:not([disabled]), input:not([disabled]), select:not([disabled]), button:not([disabled]), a[href]',
    ),
  );
}
