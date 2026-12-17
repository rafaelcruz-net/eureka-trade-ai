'use client';

import type { ReactNode } from 'react';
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
 *
 * 261213-canvas-fidelity U1 (contract C3; BR2.1, BR2.7, BR2.11): the h1 (`<testId>-title`) is drawn by the frame, with
 * the focus when the screen opens. The `tag` of the screen becomes the `titleTag` of the frame: the default of today
 * ("MODO PAPER (simulado)") when the screen gives none, `null` (no badge) passed through untouched, or the badge of
 * the screen. The mode badge of the account is never drawn on these screens, so the h1 has one badge at most.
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
   * and show none (`null`); the wizard and the bot screen, once ready, show the label of the mode of their bot.
   */
  tag?: ReactNode | null;
}) {
  return (
    <AppShell
      current="bots"
      titleId={`${testId}-title`}
      titleTestId={`${testId}-title`}
      title={title}
      // 261216-web-canvas-fidelity U1 (BR1.11; boards WebBots, WebBotNovo, WebBot): the list and the creation give no
      // badge and show the default "MODO PAPER (simulado)" of the board; the wizard and the bot screen give the mode
      // of their bot; `null` still means no badge.
      titleTag={tag ?? null}
      focusTitleKey={testId}
      // 261216-web-canvas-fidelity U3 (CI run 50144059345): one column that never grows past the main
      // (minmax(0, 1fr)), so a wide table in a card scrolls inside its own region and the page never scrolls sideways.
      className="grid grid-cols-[minmax(0,1fr)] content-start gap-4"
    >
      {children}
    </AppShell>
  );
}
