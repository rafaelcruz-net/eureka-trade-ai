import { cva, type VariantProps } from 'class-variance-authority';
import type { ComponentProps } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U1 (BR1.3, BR1.5; Estilo, Entrar): the cards of the canvas, a file of apps/web only.
 *
 * - default: the card of a screen, a border, radius 20, 24 px from 768 px (20 px below), no shadow;
 * - large: the central card of the entry, radius 24, 36 px, gap of 20 px and the shadow of the theme
 *   (--shadow-card-lg); the canvas puts a shadow only here and on the dialogs.
 *
 * A card never grows past its column (min-w-0) and a long value wraps inside it. No text of its own, no inline style.
 */
export const canvasCardVariants = cva(
  'flex min-w-0 flex-col border border-border bg-card text-card-foreground [overflow-wrap:anywhere]',
  {
    variants: {
      size: {
        default: 'gap-4 rounded-lg p-5 md:p-6',
        large: 'gap-5 rounded-xl p-9 shadow-(--shadow-card-lg)',
      },
    },
    defaultVariants: {
      size: 'default',
    },
  },
);

type CardElement = 'div' | 'section';

export type CanvasCardProps = ComponentProps<'div'> &
  VariantProps<typeof canvasCardVariants> & {
    /** A card that is a named region of its screen renders a <section> (aria-labelledby its title). */
    as?: CardElement;
  };

export function CanvasCard({ className, size, as = 'div', ...props }: CanvasCardProps) {
  const Component = as;
  return (
    <Component
      data-slot="canvas-card"
      className={cn(canvasCardVariants({ size }), className)}
      {...props}
    />
  );
}

/** The h2 of a card of the canvas: 17 px, 700 (the token text-card-title of the theme). */
export const canvasCardTitleClasses = 'my-0 text-card-title';
