'use client';

import type { MouseEvent } from 'react';
import { botMessages } from '@/features/bots/messages';

/** One part of the bot screen: the id of its h2 and the text of its shortcut. */
export type DetailPart = { id: string; label: string };

/** True when the person asked the system for reduced motion (BR2.18); false where matchMedia does not exist. */
export function prefersReducedMotion(): boolean {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
    return false;
  }
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
}

/**
 * 261206-frontend-redesign U2 (W7; BR2.4, BR2.18; decision Q1): the bar of shortcuts below the header of the bot
 * screen, in place of tabs. Each shortcut is a link to `#<part>`; the click (or the Enter, which clicks a link) scrolls
 * to the part, instantly with reduced motion and smoothly otherwise, and puts the focus on the h2 of the part, which has
 * `tabIndex=-1`. The screen gives only the parts it renders, so a shortcut never points to a missing part. Without
 * JavaScript the link still jumps to the part.
 */
export function DetailShortcuts({ items }: { items: DetailPart[] }) {
  if (items.length === 0) {
    return null;
  }

  function go(event: MouseEvent<HTMLAnchorElement>, id: string) {
    const target = document.getElementById(id);
    if (!target) {
      // The part left the screen between the render and the click: let the browser follow the link.
      return;
    }
    event.preventDefault();
    target.scrollIntoView({ behavior: prefersReducedMotion() ? 'auto' : 'smooth', block: 'start' });
    target.focus({ preventScroll: true });
  }

  return (
    <nav aria-label={botMessages.detailParts.nav} data-testid="bot-shortcuts">
      <ul className="my-0 flex list-none flex-wrap gap-2 p-0">
        {items.map((item) => (
          <li key={item.id}>
            <a
              href={`#${item.id}`}
              data-testid={`bot-shortcut-${item.id}`}
              className="inline-flex min-h-9 items-center rounded-md border border-border bg-card px-3 text-sm font-medium text-foreground no-underline transition-colors duration-150 hover:bg-muted"
              onClick={(event) => go(event, item.id)}
            >
              {item.label}
            </a>
          </li>
        ))}
      </ul>
    </nav>
  );
}
