import { clsx, type ClassValue } from 'clsx';
import { extendTailwindMerge } from 'tailwind-merge';

/**
 * 261216-web-canvas-fidelity U1 (BR1.3): the names of the theme.css tokens of the canvas, so tailwind-merge knows that
 * `text-support` is a font size (not a color that `text-text-secondary` would replace), `rounded-inner` a radius,
 * `max-w-form` a container width and `w-nav` a spacing. The same file is copied to apps/admin (parity test).
 */
const twMerge = extendTailwindMerge({
  extend: {
    theme: {
      text: ['title', 'section', 'subtitle', 'card-title', 'support', 'section-label'],
      radius: ['inner', 'option'],
      container: ['content', 'form', 'account'],
      spacing: ['nav', 'topbar'],
    },
  },
});

/**
 * 261206-frontend-redesign U1 (contract C2, BR1.7): joins class names and lets the last Tailwind class of a group win,
 * so a screen can pass `className` to a component of src/components/ui and override one of its classes.
 */
export function cn(...inputs: ClassValue[]): string {
  return twMerge(clsx(inputs));
}
