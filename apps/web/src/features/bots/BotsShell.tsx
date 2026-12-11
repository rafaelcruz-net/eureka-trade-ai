'use client';

import { useEffect, useRef, type ReactNode } from 'react';
import { AppShell } from '@/components/shell/AppShell';
import { Badge } from '@/components/ui/badge';
import { botMessages } from '@/features/bots/messages';

/**
 * Title and content of the bot screens (list, S4 wizard, S5 bot screen) inside the single shell of U9, where they all
 * mark "Bots PAPER" in the main navigation (BR6.2 of U9): "MODO PAPER (simulado)" in the title, the h1 equal to the
 * menu item on the list, and the focus on the title when the screen opens (BR6.4, NFR11.1).
 *
 * 261206-frontend-redesign U2 (W4 to W7; BR2.12): the same title with the classes of the theme; the content of the
 * screen stacks with a gap of 16 px. The focused h1 keeps the global focus outline.
 */
export function BotsShell({
  title,
  testId,
  children,
  // 261210-restyle-v2 U2 (BR6.4): the label of the mode is the `paper` badge, the color of the simulated mode only.
  tag = <Badge variant="paper">{botMessages.paperLabel}</Badge>,
}: {
  title: string;
  testId: string;
  children: ReactNode;
  /**
   * 261121-paper-real-unico U1 (BR4.2, BR1.6): the label next to the title. The list and the creation hold both modes
   * and show none; the wizard shows the label of the mode of its bot; the bot screen keeps the PAPER label.
   */
  tag?: ReactNode;
}) {
  const heading = useRef<HTMLHeadingElement>(null);
  useEffect(() => heading.current?.focus(), []);
  return (
    <AppShell current="bots" titleId={`${testId}-title`} className="grid content-start gap-4">
      <h1
        id={`${testId}-title`}
        ref={heading}
        tabIndex={-1}
        data-testid={`${testId}-title`}
        className="my-0 flex flex-wrap items-center gap-2 text-2xl leading-8 font-semibold"
      >
        {title} {tag}
      </h1>
      {children}
    </AppShell>
  );
}
