import { cva, type VariantProps } from 'class-variance-authority';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U2 (BR2.12; boards Main and Scanner): the round avatar of a token, a file of apps/web only.
 * The colors of the PAPER pair of the theme and the first two letters of the symbol, in bold: 32 px with 12 px in the
 * list of the dashboard (`sm`), 36 px with 12 px in the table of the scanner (`md`), 40 px with 13 px in the detail
 * (`lg`). Decorative (aria-hidden): the symbol is always written next to it. No inline style.
 */
export const tokenAvatarVariants = cva(
  'inline-flex flex-none items-center justify-center rounded-full bg-badge-paper-bg font-bold text-badge-paper-fg',
  {
    variants: {
      size: {
        sm: 'size-8 text-xs',
        md: 'size-9 text-xs',
        lg: 'size-10 text-support',
      },
    },
    defaultVariants: {
      size: 'sm',
    },
  },
);

/** The initials of a symbol: its first two letters or digits, in capitals ("TOKEN A" → "TO", "bonk" → "BO"). */
export function tokenInitials(symbol: string): string {
  return symbol
    .replace(/[^\p{L}\p{N}]/gu, '')
    .slice(0, 2)
    .toLocaleUpperCase('pt-BR');
}

export type TokenAvatarProps = VariantProps<typeof tokenAvatarVariants> & {
  symbol: string;
  className?: string;
};

export function TokenAvatar({ symbol, size, className }: TokenAvatarProps) {
  return (
    <span
      aria-hidden="true"
      data-slot="token-avatar"
      className={cn(tokenAvatarVariants({ size }), className)}
    >
      {tokenInitials(symbol)}
    </span>
  );
}
