import type { ComponentProps, ReactNode } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U3 (BR3.11; boards WebBotNovo and WebRealModo): the option card of the canvas, a file of
 * apps/web only. A <label> around a NATIVE radio (or checkbox) input, so a spec still drives it with `check()` by its
 * role and name and the keyboard reaches it: radius 16 (--radius-option), a 1 px border of the line, 16 px of padding
 * and 14 px between the input and the texts; the chosen one with the border of the accent and the background of a
 * selected option of the theme (never the color alone: the input is checked). Title 15 px 700, description 14 px in the
 * support color. The input is 18 px with the accent color.
 *
 * The texts come from the screen (title, description); no text of its own, no inline style.
 */
export const optionCardClasses =
  'flex cursor-pointer items-start gap-3.5 rounded-option border border-border bg-card p-4 transition-colors duration-150 has-[input:checked]:border-primary has-[input:checked]:bg-option-selected has-[input:focus-visible]:ring-2 has-[input:focus-visible]:ring-ring has-[input:disabled]:cursor-not-allowed has-[input:disabled]:opacity-60';

export type OptionCardProps = Omit<ComponentProps<'input'>, 'title'> & {
  title: ReactNode;
  description?: ReactNode;
  /** Classes of the <label>; the props of the input are the others. */
  labelClassName?: string;
  /** The data-testid of the <label> (the input keeps its own `data-testid`). */
  cardTestId?: string;
};

export function OptionCard({
  title,
  description,
  labelClassName,
  cardTestId,
  className,
  type = 'radio',
  ...input
}: OptionCardProps) {
  return (
    <label
      data-slot="option-card"
      data-testid={cardTestId}
      className={cn(optionCardClasses, labelClassName)}
    >
      <input
        type={type}
        className={cn('mt-1 size-[18px] flex-none accent-primary outline-none', className)}
        {...input}
      />
      <span className="flex min-w-0 flex-col gap-0.5">
        <span className="font-bold">{title}</span>
        {description ? <span className="text-sm text-text-secondary">{description}</span> : null}
      </span>
    </label>
  );
}
