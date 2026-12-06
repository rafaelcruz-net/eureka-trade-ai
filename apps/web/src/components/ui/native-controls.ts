import { fieldClasses } from '@/components/ui/input';

/**
 * 261206-frontend-redesign U1 (contract C2 `nativeControlClasses`; BR1.8; team.md "Controles que os testes dirigem"):
 * a <select>, a checkbox or a radio that a spec (selectOption, check) or a Jest test (selectOptions) drives stays the
 * native element; only its look comes from the theme. `accent-primary` colors the native mark; the focus ring keeps
 * 3:1 on every surface.
 */
export const nativeControlClasses = {
  select: `${fieldClasses} cursor-pointer pr-8`,
  checkbox:
    'size-4 shrink-0 cursor-pointer rounded-sm border border-input accent-primary outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:cursor-not-allowed disabled:opacity-60',
  radio:
    'size-4 shrink-0 cursor-pointer rounded-full border border-input accent-primary outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:cursor-not-allowed disabled:opacity-60',
} as const;
