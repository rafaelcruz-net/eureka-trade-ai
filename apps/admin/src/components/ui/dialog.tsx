'use client';

import * as DialogPrimitive from '@radix-ui/react-dialog';
import type { ComponentProps } from 'react';
import { cn } from '@/lib/utils';

/**
 * shadcn/ui Dialog (contract C2; BR1.7, BR1.19, BR1.21, BR1.22): the Radix Dialog, which traps the focus, closes with
 * Esc and locks the scroll of the page. The <style> of that lock takes the nonce registered by the NonceProvider. The
 * close button of the shadcn/ui copy is gone: every dialog of the app has its own "Cancelar" or "Fechar" with the text
 * of its catalog (no text lives in src/components/ui).
 */
export const Dialog = DialogPrimitive.Root;
export const DialogTrigger = DialogPrimitive.Trigger;
export const DialogPortal = DialogPrimitive.Portal;
export const DialogClose = DialogPrimitive.Close;

/** 261210-restyle-v2 U1 (BR1.4): the overlay takes --overlay of the theme, lighter in the light palette. */
export const overlayClasses =
  'fixed inset-0 z-50 bg-overlay data-[state=open]:animate-overlay-in data-[state=closed]:animate-overlay-out';

export const dialogContentClasses =
  'fixed top-1/2 left-1/2 z-50 grid max-h-[calc(100dvh-2rem)] w-[calc(100%-2rem)] max-w-lg -translate-x-1/2 -translate-y-1/2 gap-4 overflow-y-auto rounded-lg border border-border bg-popover p-6 text-popover-foreground shadow-lg outline-none [overflow-wrap:anywhere] data-[state=open]:animate-dialog-in data-[state=closed]:animate-dialog-out';

export function DialogOverlay({
  className,
  ...props
}: ComponentProps<typeof DialogPrimitive.Overlay>) {
  return (
    <DialogPrimitive.Overlay
      data-slot="dialog-overlay"
      className={cn(overlayClasses, className)}
      {...props}
    />
  );
}

/**
 * `portal={false}` keeps the dialog where the screen renders it (as the dialogs of today were), so the content exists in
 * the same render as the screen and a focus the screen sets on mount is kept (Radix does not move a focus that is
 * already inside). The overlay, the focus trap and the scroll lock are the same either way.
 */
export function DialogContent({
  className,
  children,
  portal = true,
  ...props
}: ComponentProps<typeof DialogPrimitive.Content> & { portal?: boolean }) {
  const body = (
    <>
      <DialogOverlay />
      <DialogPrimitive.Content
        data-slot="dialog-content"
        className={cn(dialogContentClasses, className)}
        {...props}
      >
        {children}
      </DialogPrimitive.Content>
    </>
  );
  return portal ? <DialogPortal>{body}</DialogPortal> : body;
}

export function DialogHeader({ className, ...props }: ComponentProps<'div'>) {
  return <div data-slot="dialog-header" className={cn('grid gap-2', className)} {...props} />;
}

export function DialogFooter({ className, ...props }: ComponentProps<'div'>) {
  return (
    <div
      data-slot="dialog-footer"
      className={cn('flex flex-col-reverse gap-2 sm:flex-row sm:justify-end', className)}
      {...props}
    />
  );
}

export function DialogTitle({ className, ...props }: ComponentProps<typeof DialogPrimitive.Title>) {
  return (
    <DialogPrimitive.Title
      data-slot="dialog-title"
      className={cn('text-lg leading-7 font-semibold', className)}
      {...props}
    />
  );
}

export function DialogDescription({
  className,
  ...props
}: ComponentProps<typeof DialogPrimitive.Description>) {
  return (
    <DialogPrimitive.Description
      data-slot="dialog-description"
      className={cn('text-sm text-muted-foreground', className)}
      {...props}
    />
  );
}
