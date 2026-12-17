import type { ComponentProps } from 'react';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U3 (BR3.12; board WebBot "Filtros em uso"): a rule of a filter as an item of a list, a
 * file of apps/web only: the chip surface, radius 12, 10 px 12 px, 14 px. The list of the screen holds the items
 * (`ruleChipListClasses`). No text of its own, no inline style.
 */
export const ruleChipListClasses = 'm-0 flex list-none flex-col gap-2 p-0 text-sm';

export function RuleChip({ className, ...props }: ComponentProps<'li'>) {
  return (
    <li
      data-slot="rule-chip"
      className={cn('rounded-md bg-muted px-3 py-2.5 [overflow-wrap:anywhere]', className)}
      {...props}
    />
  );
}
