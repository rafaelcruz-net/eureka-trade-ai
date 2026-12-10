'use client';

import * as SheetPrimitive from '@radix-ui/react-dialog';
import type { ComponentProps } from 'react';
import { overlayClasses } from '@/components/ui/dialog';
import { cn } from '@/lib/utils';

/**
 * shadcn/ui Sheet (contract C2; BR1.7, BR1.13, BR1.19, BR1.22): a side panel over the Radix Dialog, opened from the left
 * by the menu button below 1280 px. The focus enters it and stays inside; Esc or a click outside close it and the focus
 * goes back to the button. Same scroll lock and nonce as the Dialog. The close button of the shadcn/ui copy is gone:
 * the screen gives its own, with the text of its catalog.
 *
 * 261210-restyle-v2 U1 (BR5.2): the panel has the width of the menu of the canvas (232 px) and the overlay of the theme.
 */
export const Sheet = SheetPrimitive.Root;
export const SheetTrigger = SheetPrimitive.Trigger;
export const SheetClose = SheetPrimitive.Close;

export function SheetContent({
  className,
  children,
  ...props
}: ComponentProps<typeof SheetPrimitive.Content>) {
  return (
    <SheetPrimitive.Portal>
      <SheetPrimitive.Overlay data-slot="sheet-overlay" className={overlayClasses} />
      <SheetPrimitive.Content
        data-slot="sheet-content"
        className={cn(
          'fixed inset-y-0 left-0 z-50 flex h-full w-58 max-w-[85vw] flex-col gap-7 overflow-y-auto border-r border-border bg-sidebar px-4 py-6 text-foreground shadow-lg outline-none data-[state=open]:animate-sheet-in data-[state=closed]:animate-sheet-out',
          className,
        )}
        {...props}
      >
        {children}
      </SheetPrimitive.Content>
    </SheetPrimitive.Portal>
  );
}

export function SheetTitle({ className, ...props }: ComponentProps<typeof SheetPrimitive.Title>) {
  return (
    <SheetPrimitive.Title
      data-slot="sheet-title"
      className={cn('text-base font-semibold', className)}
      {...props}
    />
  );
}

export function SheetDescription({
  className,
  ...props
}: ComponentProps<typeof SheetPrimitive.Description>) {
  return (
    <SheetPrimitive.Description
      data-slot="sheet-description"
      className={cn('text-sm text-muted-foreground', className)}
      {...props}
    />
  );
}
