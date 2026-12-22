import { hydrateRoot, type Root } from 'react-dom/client';
import { ThemeToggle } from '@/components/ThemeToggle';
import { InviteForm } from '@/features/invite/InviteForm';
import { focusInvite } from '@/features/invite/ids';
import { FORM_ISLAND, INVITE_LINK, THEME_ISLAND } from '@/islands';

function required(selector: string): HTMLElement {
  const element = document.querySelector<HTMLElement>(selector);
  if (!element) {
    throw new Error(`The page has no ${selector}`);
  }
  return element;
}

/**
 * 261221-site-comercial U1 (F1, BR4.8, BR4.9): the script of the site turns on only the theme button and the form; the
 * rest of the page is plain HTML. "Pedir convite" of the header moves the focus instead of only the scroll.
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
  ];
  required(`[data-testid="${INVITE_LINK}"]`).addEventListener('click', (event) => {
    // The own jump of the browser would take the focus away from the field afterwards.
    event.preventDefault();
    focusInvite();
  });
  return roots;
}
