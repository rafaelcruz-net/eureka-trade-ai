'use client';

import { useEffect, useRef, type ReactNode } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261213-canvas-fidelity U1 (contracts C3 and C4; BR1.1, BR2.1, BR2.3, BR2.7, BR2.11; artboards WebTop and AdminTop):
 * the single h1 of a screen with a session, drawn by the frame of each app (the TopBar of apps/web, the AdminLayout of
 * apps/admin). The same code in both apps (parity in apps/admin/src/lib/theme/parity.test.ts).
 *
 * - `id` and `testId` keep the id and the data-testid of the h1 of today; the `main` points at the id.
 * - `tag` is the single badge of the title, drawn INSIDE the h1, after the text (BR2.7), so the specs that read the
 *   mode in the h1 (`bot-title` with "SIMULADO", the REAL badge of the REAL screens) keep reading it there.
 * - `focusKey`: with a value, the h1 takes tabIndex=-1 and the focus when it mounts and every time the value changes
 *   (the detail of a data request focuses the title again when the request loads).
 * - `focusable`: only tabIndex=-1, without moving the focus (the P&L screen).
 *
 * - `describedBy`: optional id of an element that describes the screen, written in `aria-describedby` of the h1
 *   (261213-canvas-fidelity U5, BR1.4: the note of the admin frame). Without it the h1 is the one of today.
 *
 * The title class of the canvas: 24 px, bold (700) with -0.02em of tracking (tracking-title of theme.css). No text of
 * its own and no style attribute (BR5.1, BR6.3).
 */
export const pageHeadingClasses =
  'my-0 inline-flex min-w-0 flex-wrap items-center gap-x-3 gap-y-1 text-2xl leading-8 font-bold tracking-title text-foreground [overflow-wrap:anywhere]';

export type PageHeadingProps = {
  id: string;
  children: ReactNode;
  tag?: ReactNode;
  testId?: string;
  focusKey?: string;
  focusable?: boolean;
  className?: string;
  describedBy?: string;
};

export function PageHeading({
  id,
  children,
  tag,
  testId,
  focusKey,
  focusable = false,
  className,
  describedBy,
}: PageHeadingProps) {
  const ref = useRef<HTMLHeadingElement>(null);
  const focusOnKey = focusKey !== undefined;

  useEffect(() => {
    if (focusOnKey) {
      ref.current?.focus();
    }
  }, [focusOnKey, focusKey]);

  return (
    <h1
      ref={ref}
      id={id}
      data-testid={testId}
      aria-describedby={describedBy}
      tabIndex={focusOnKey || focusable ? -1 : undefined}
      className={cn(pageHeadingClasses, className)}
    >
      {children}
      {tag ?? null}
    </h1>
  );
}
