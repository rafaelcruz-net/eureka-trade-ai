import { Slot } from '@radix-ui/react-slot';
import { cva, type VariantProps } from 'class-variance-authority';
import type { ComponentProps } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U1 (BR1.2, BR1.4, BR1.5; Estilo, WebTop, Entrar): the button of the canvas, a file of
 * apps/web only (the shared kit of src/components/ui stays equal to apps/admin, whose look must not change; the
 * closed list of the parity test of apps/admin names this file).
 *
 * A pill, never underlined (a Link with these classes looks like a button, never like a text link). Variants: primary
 * (accent, 700), secondary (border of the canvas --btn-border, surface, 600), quiet (transparent, support color, 600)
 * and money (the color of an action on money, 700). Sizes: sm 40 px (top bar and rows, 0 16 px, 14 px), md 44 px
 * (0 20 px, 15 px), lg 52 px (16 px, 700) and toggle 40 px (0 14 px, the "Tema escuro" button). Classes only, no text
 * of its own, no inline style.
 */
export const canvasButtonVariants = cva(
  "inline-flex shrink-0 items-center justify-center gap-2 whitespace-nowrap rounded-full font-semibold no-underline transition-colors duration-150 cursor-pointer outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:pointer-events-none disabled:opacity-60 aria-disabled:opacity-60 [&_svg]:pointer-events-none [&_svg]:shrink-0 [&_svg:not([class*='size-'])]:size-5",
  {
    variants: {
      variant: {
        primary: 'bg-primary font-bold text-primary-foreground hover:bg-primary/90',
        secondary: 'border border-btn-border bg-card text-foreground hover:bg-muted',
        quiet: 'bg-transparent text-text-secondary hover:bg-muted hover:text-foreground',
        money: 'bg-destructive font-bold text-primary-foreground hover:bg-destructive/90',
      },
      size: {
        sm: 'min-h-10 px-4 text-sm',
        md: 'min-h-11 px-5 text-base',
        lg: 'min-h-13 px-6 text-[1rem] font-bold',
        toggle: "min-h-10 px-3.5 text-sm [&_svg:not([class*='size-'])]:size-[18px]",
      },
    },
    defaultVariants: {
      variant: 'primary',
      size: 'md',
    },
  },
);

/**
 * A link of text of the canvas: the link color of the theme, underlined, darker on hover. Never the classes of a
 * button, and a button never takes these.
 */
export const canvasTextLinkClasses = 'text-link underline hover:text-link-hover';

export type CanvasButtonProps = ComponentProps<'button'> &
  VariantProps<typeof canvasButtonVariants> & {
    /** Hands the classes to the child (a Next.js Link, for instance) instead of rendering a <button>. */
    asChild?: boolean;
  };

export function CanvasButton({
  className,
  variant,
  size,
  asChild = false,
  ...props
}: CanvasButtonProps) {
  const Component = asChild ? Slot : 'button';
  return (
    <Component
      data-slot="canvas-button"
      className={cn(canvasButtonVariants({ variant, size }), className)}
      {...props}
    />
  );
}
