'use client';

import { useEffect, type ReactNode } from 'react';
import {
  CanvasDialog as DialogRoot,
  CanvasDialogContent as DialogContent,
  CanvasDialogTitle as DialogTitle,
} from '@/components/ui/canvas-dialog';

/**
 * Modal dialog of the bot screens (NFR11.1, logical-components.md "Diálogos"): the focus enters the dialog and stays
 * inside it (Tab and Shift+Tab cycle), Esc or "Cancelar" close it without effect, and the focus returns to the button
 * that opened it.
 *
 * 261206-frontend-redesign U1 (contract C3; BR1.19, BR1.21): the same public props, title, role and data-testid, with
 * the Radix Dialog inside. Its scroll lock carries the nonce of the request (NonceProvider). As before, a click outside
 * does not close it: only Esc and the buttons of the screen do.
 */
export function Dialog({
  title,
  testId,
  onClose,
  returnFocusTo,
  children,
}: {
  title: string;
  testId: string;
  onClose: () => void;
  returnFocusTo?: HTMLElement | null;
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
        aria-describedby={undefined}
        data-testid={testId}
        onOpenAutoFocus={(event) => {
          // The first control of the dialog, links included (Radix skips links by default). Radix does not call this
          // when the screen already put the focus inside on mount ("Cancelar", for instance).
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
      'button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), a[href], [tabindex="0"]',
    ),
  );
}

/** A market term with its explanation, shown on hover and on keyboard focus (NFR14.1, CT-UX-1). */
export function Term({
  label,
  explanation,
  testId,
}: {
  label: string;
  explanation: string;
  testId: string;
}) {
  // 261206-frontend-redesign U2 (BR2.12, BR2.16): the same term and its own tip with Tailwind classes; the tip shows on
  // hover and on focus, and the global focus outline stays visible on the term.
  return (
    <span
      className="group relative cursor-help underline decoration-dotted underline-offset-4"
      tabIndex={0}
      aria-describedby={`${testId}-tip`}
      data-testid={testId}
    >
      {label}
      <span
        role="tooltip"
        id={`${testId}-tip`}
        className="absolute top-full left-0 z-10 hidden w-[min(20rem,calc(100vw-2rem))] rounded-md border border-border bg-popover p-2 text-sm font-normal text-popover-foreground no-underline shadow-md group-hover:block group-focus:block"
      >
        {explanation}
      </span>
    </span>
  );
}
