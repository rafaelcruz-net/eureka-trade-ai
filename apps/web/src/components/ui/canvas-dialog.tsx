'use client';

import * as DialogPrimitive from '@radix-ui/react-dialog';
import type { ComponentProps } from 'react';
import { DialogOverlay, DialogPortal } from '@/components/ui/dialog';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U3 (BR3.13; board WebRealModo, the confirmation dialog): the dialog of the canvas, a file
 * of apps/web only (the shared components/ui/dialog.tsx stays equal to apps/admin, whose look must not change; the
 * closed list of the parity test of apps/admin names this file). The same Radix Dialog: it traps the focus, closes with
 * Esc and locks the scroll of the page with a <style> that takes the nonce registered by the NonceProvider, as every
 * dialog of today; the overlay of the theme.
 *
 * The look of the board: the surface with the border of the line, radius 24, 28 px of padding, 14 px between its parts,
 * the shadow of the theme (--shadow-dialog, never a shadow of the Tailwind defaults); the title 20 px 700; the
 * description 15 px in the support color; the buttons at the end with 10 px between them. No text of its own (every
 * dialog has its own buttons with the texts of its catalog), no inline style.
 */
export const canvasDialogContentClasses =
  'fixed top-1/2 left-1/2 z-50 flex max-h-[calc(100dvh-2rem)] w-[calc(100%-2rem)] max-w-lg -translate-x-1/2 -translate-y-1/2 flex-col gap-3.5 overflow-y-auto rounded-xl border border-border bg-card p-7 text-card-foreground shadow-(--shadow-dialog) outline-none [overflow-wrap:anywhere] data-[state=open]:animate-dialog-in data-[state=closed]:animate-dialog-out';

export const canvasDialogTitleClasses = 'm-0 text-[1.25rem] leading-snug font-bold';

export const CanvasDialog = DialogPrimitive.Root;
export const CanvasDialogClose = DialogPrimitive.Close;

/** `portal={false}` keeps the dialog where the screen renders it, as the dialogs of the bots do. */
export function CanvasDialogContent({
  className,
  children,
  portal = true,
  ...props
}: ComponentProps<typeof DialogPrimitive.Content> & { portal?: boolean }) {
  const body = (
    <>
      <DialogOverlay />
      <DialogPrimitive.Content
        data-slot="canvas-dialog-content"
        className={cn(canvasDialogContentClasses, className)}
        {...props}
      >
        {children}
      </DialogPrimitive.Content>
    </>
  );
  return portal ? <DialogPortal>{body}</DialogPortal> : body;
}

export function CanvasDialogTitle({
  className,
  ...props
}: ComponentProps<typeof DialogPrimitive.Title>) {
  return (
    <DialogPrimitive.Title
      data-slot="canvas-dialog-title"
      className={cn(canvasDialogTitleClasses, className)}
      {...props}
    />
  );
}

export function CanvasDialogDescription({
  className,
  ...props
}: ComponentProps<typeof DialogPrimitive.Description>) {
  return (
    <DialogPrimitive.Description
      data-slot="canvas-dialog-description"
      className={cn('m-0 text-base text-text-secondary', className)}
      {...props}
    />
  );
}

/** The buttons of the dialog, at the end, 10 px apart; they wrap on a narrow screen. */
export function CanvasDialogFooter({ className, ...props }: ComponentProps<'div'>) {
  return (
    <div
      data-slot="canvas-dialog-footer"
      className={cn('flex flex-wrap justify-end gap-2.5', className)}
      {...props}
    />
  );
}
