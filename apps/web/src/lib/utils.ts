import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';

/**
 * 261206-frontend-redesign U1 (contract C2, BR1.7): joins class names and lets the last Tailwind class of a group win,
 * so a screen can pass `className` to a component of src/components/ui and override one of its classes.
 */
export function cn(...inputs: ClassValue[]): string {
  return twMerge(clsx(inputs));
}
