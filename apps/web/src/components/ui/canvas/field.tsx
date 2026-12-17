import type { ComponentProps, ReactNode } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U1 (BR1.4, BR1.5; Estilo): the label and the field of the canvas, a file of apps/web only.
 *
 * - label: 13 px, 600, the support color, 6 px above its field;
 * - field: 44 px, radius 12, the border of the canvas (--btn-border, without the 3:1 requirement by decision of the
 *   founder; the focus ring keeps 3:1), the surface, 0 14 px, 15 px, 400.
 *
 * The texts (label, help, error) come from the catalog of the screen, by property. No inline style.
 */
export const canvasLabelClasses = 'text-support font-semibold text-text-secondary';

export const canvasInputClasses = cn(
  'h-11 w-full min-w-0 rounded-md border border-btn-border bg-card px-3.5 text-base font-normal text-foreground transition-colors duration-150 outline-none placeholder:text-muted-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:cursor-not-allowed disabled:opacity-60 aria-invalid:border-destructive',
);

export function CanvasLabel({ className, ...props }: ComponentProps<'label'>) {
  // The label is associated with its field by htmlFor, passed by the caller.
  return (
    <label data-slot="canvas-label" className={cn(canvasLabelClasses, className)} {...props} />
  );
}

export function CanvasInput({ className, type = 'text', ...props }: ComponentProps<'input'>) {
  return (
    <input
      type={type}
      data-slot="canvas-input"
      className={cn(canvasInputClasses, className)}
      {...props}
    />
  );
}

export type CanvasFieldProps = Omit<ComponentProps<'input'>, 'id'> & {
  /** The id of the input, also used to build the ids of the help and of the error. */
  id: string;
  label: ReactNode;
  help?: ReactNode;
  error?: ReactNode;
  /** 261216-web-canvas-fidelity U2: the data-testid of the error, when a screen keeps the one of today. */
  errorTestId?: string;
};

/**
 * A label above its field, with the optional help and error linked by aria-describedby; with an error the field is
 * aria-invalid. The error is a text, never only a color.
 */
export function CanvasField({
  id,
  label,
  help,
  error,
  errorTestId,
  className,
  ...props
}: CanvasFieldProps) {
  const helpId = help ? `${id}-help` : undefined;
  const errorId = error ? `${id}-error` : undefined;
  const describedBy = [helpId, errorId].filter(Boolean).join(' ') || undefined;
  return (
    <div data-slot="canvas-field" className={cn('grid min-w-0 gap-1.5', className)}>
      <CanvasLabel htmlFor={id}>{label}</CanvasLabel>
      <CanvasInput
        id={id}
        aria-describedby={describedBy}
        aria-invalid={error ? true : undefined}
        {...props}
      />
      {help ? (
        <p id={helpId} className="my-0 text-support text-muted-foreground">
          {help}
        </p>
      ) : null}
      {error ? (
        <p id={errorId} className="my-0 text-support text-destructive" data-testid={errorTestId}>
          {error}
        </p>
      ) : null}
    </div>
  );
}
