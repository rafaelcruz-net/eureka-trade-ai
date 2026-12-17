import type { LucideIcon } from 'lucide-react';
import type { ComponentProps } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U1 (BR1.3, BR1.5; Entrar, Estilo): the notice of the canvas, a file of apps/web only. A
 * row with 12 px of gap on the chip surface (--muted), radius 14 (--radius-inner), 14 px of padding, 14 px of text in
 * the support color, no border; the icon (20 px, stroke 1.8) is decorative (aria-hidden), the text says it all.
 *
 * It sets no role of its own: the screen passes `role="status"` or `role="note"` when the notice needs one. No text of
 * its own, no inline style.
 */
export const canvasNoticeClasses = cn(
  'flex items-start gap-3 rounded-inner bg-muted p-3.5 text-sm text-text-secondary [&_p]:my-0',
);

export type CanvasNoticeProps = ComponentProps<'div'> & {
  icon?: LucideIcon;
};

export function CanvasNotice({ className, icon: Icon, children, ...props }: CanvasNoticeProps) {
  return (
    <div data-slot="canvas-notice" className={cn(canvasNoticeClasses, className)} {...props}>
      {Icon ? (
        <Icon
          aria-hidden="true"
          focusable="false"
          strokeWidth={1.8}
          className="mt-px size-5 flex-none"
          data-slot="canvas-notice-icon"
        />
      ) : null}
      <div className="min-w-0">{children}</div>
    </div>
  );
}
