import { messages } from '@/lib/i18n/messages';

/** The square with the "M" of the brand, in the header (36 px) and in the footer (32 px); the name stands beside it. */
export function BrandMark({ className }: { className: string }) {
  return (
    <span
      aria-hidden="true"
      className={`inline-flex flex-none items-center justify-center bg-primary font-bold text-primary-foreground ${className}`}
    >
      {messages.app.initial}
    </span>
  );
}
