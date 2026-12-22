import { hydrateRoot, type Root } from 'react-dom/client';
import { ThemeToggle } from '@/components/ThemeToggle';
import { FaqAccordion } from '@/features/faq/FaqAccordion';
import { InviteForm } from '@/features/invite/InviteForm';
import { focusInvite } from '@/features/invite/ids';
import { followPreviewRegion } from '@/features/preview/scroll-region';
import { ASK_INVITE, FAQ_ISLAND, FORM_ISLAND, PREVIEW_REGION, THEME_ISLAND } from '@/islands';
import { messages } from '@/lib/i18n/messages';

function required(selector: string): HTMLElement {
  const element = document.querySelector<HTMLElement>(selector);
  if (!element) {
    throw new Error(`The page has no ${selector}`);
  }
  return element;
}

/**
 * 261221-site-comercial U1 (F1, BR4.8, BR4.9) and U4 (F1 to F4): the script of the site turns on only the theme button,
 * the form and the questions, and follows the width of the preview; the rest of the page is plain HTML. "Pedir
 * convite", in the header and in the final call, moves the focus instead of only the scroll.
 */
export function activate(): Root[] {
  const form = required(`[data-island="${FORM_ISLAND}"]`);
  const apiOrigin = form.dataset['apiOrigin'];
  if (!apiOrigin) {
    throw new Error('The form has no origin of the api');
  }
  const roots = [
    hydrateRoot(required(`[data-island="${THEME_ISLAND}"]`), <ThemeToggle />),
    hydrateRoot(form, <InviteForm apiOrigin={apiOrigin} />),
    hydrateRoot(
      required(`[data-island="${FAQ_ISLAND}"]`),
      <FaqAccordion items={messages.faq.items} />,
    ),
  ];
  required(ASK_INVITE);
  for (const link of document.querySelectorAll(ASK_INVITE)) {
    link.addEventListener('click', (event) => {
      // The own jump of the browser would take the focus away from the field afterwards.
      event.preventDefault();
      focusInvite();
    });
  }
  followPreviewRegion(required(`[data-testid="${PREVIEW_REGION}"]`));
  return roots;
}
