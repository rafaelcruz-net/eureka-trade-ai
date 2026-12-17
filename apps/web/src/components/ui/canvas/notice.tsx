import { cva, type VariantProps } from 'class-variance-authority';
import type { LucideIcon } from 'lucide-react';
import type { ComponentProps } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U1 (BR1.3, BR1.5; Entrar, Estilo): the notice of the canvas, a file of apps/web only. A
 * row with 12 px of gap on the chip surface (--muted), radius 14 (--radius-inner), 14 px of padding, 14 px of text in
 * the support color, no border; the icon (20 px, stroke 1.8) is decorative (aria-hidden), the text says it all.
 *
 * 261216-web-canvas-fidelity U2 (BR2.12, BR2.13; boards Main and Scanner): the variant `warning`, the notice of the
 * sources of the dashboard and of the scanner: the warning background and border of the theme, the warning text
 * color, radius 14, 12 px 16 px, 14 px, the icon centred on the row.
 *
 * It sets no role of its own: the screen passes `role="status"` or `role="note"` when the notice needs one. No text of
 * its own, no inline style.
 */
export const canvasNoticeVariants = cva('flex gap-3 rounded-inner text-sm [&_p]:my-0', {
  variants: {
    variant: {
      default: 'items-start bg-muted p-3.5 text-text-secondary',
      warning:
        'items-center border border-warning-border bg-warning-background px-4 py-3 text-warning',
    },
  },
  defaultVariants: {
    variant: 'default',
  },
});

/** The classes of the default notice (the entry and the account read them). */
export const canvasNoticeClasses = canvasNoticeVariants({ variant: 'default' });

export type CanvasNoticeProps = ComponentProps<'div'> &
  VariantProps<typeof canvasNoticeVariants> & {
    icon?: LucideIcon;
  };

export function CanvasNotice({
  className,
  variant,
  icon: Icon,
  children,
  ...props
}: CanvasNoticeProps) {
  return (
    <div
      data-slot="canvas-notice"
      data-variant={variant ?? 'default'}
      className={cn(canvasNoticeVariants({ variant }), className)}
      {...props}
    >
      {Icon ? (
        <Icon
          aria-hidden="true"
          focusable="false"
          strokeWidth={1.8}
          className={cn('size-5 flex-none', variant === 'warning' ? '' : 'mt-px')}
          data-slot="canvas-notice-icon"
        />
      ) : null}
      <div className="min-w-0">{children}</div>
    </div>
  );
}
