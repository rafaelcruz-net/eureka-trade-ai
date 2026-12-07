'use client';

import * as AlertDialogPrimitive from '@radix-ui/react-alert-dialog';
import type { ComponentProps } from 'react';
import { dialogContentClasses, overlayClasses } from '@/components/ui/dialog';
import { cn } from '@/lib/utils';

/**
 * shadcn/ui AlertDialog (contract C2; BR1.7, BR1.19, BR1.21): the Radix AlertDialog (role="alertdialog"), for the
 * confirmations that cannot close by a click outside. Same scroll lock, same nonce, same look as the Dialog. The
 * actions are the buttons of each screen, with the text of its catalog.
 */
export const AlertDialog = AlertDialogPrimitive.Root;
export const AlertDialogTrigger = AlertDialogPrimitive.Trigger;
export const AlertDialogPortal = AlertDialogPrimitive.Portal;
export const AlertDialogAction = AlertDialogPrimitive.Action;
export const AlertDialogCancel = AlertDialogPrimitive.Cancel;

export function AlertDialogOverlay({
  className,
  ...props
}: ComponentProps<typeof AlertDialogPrimitive.Overlay>) {
  return (
    <AlertDialogPrimitive.Overlay
      data-slot="alert-dialog-overlay"
      className={cn(overlayClasses, className)}
      {...props}
    />
  );
}

/** `portal={false}` keeps the dialog where the screen renders it (see DialogContent). */
export function AlertDialogContent({
  className,
  children,
  portal = true,
  ...props
}: ComponentProps<typeof AlertDialogPrimitive.Content> & { portal?: boolean }) {
  const body = (
    <>
      <AlertDialogOverlay />
      <AlertDialogPrimitive.Content
        data-slot="alert-dialog-content"
        className={cn(dialogContentClasses, className)}
        {...props}
      >
        {children}
      </AlertDialogPrimitive.Content>
    </>
  );
  return portal ? <AlertDialogPortal>{body}</AlertDialogPortal> : body;
}

export function AlertDialogTitle({
  className,
  ...props
}: ComponentProps<typeof AlertDialogPrimitive.Title>) {
  return (
    <AlertDialogPrimitive.Title
      data-slot="alert-dialog-title"
      className={cn('text-lg leading-7 font-semibold', className)}
      {...props}
    />
  );
}

export function AlertDialogDescription({
  className,
  ...props
}: ComponentProps<typeof AlertDialogPrimitive.Description>) {
  return (
    <AlertDialogPrimitive.Description
      data-slot="alert-dialog-description"
      className={cn('text-sm text-muted-foreground', className)}
      {...props}
    />
  );
}
