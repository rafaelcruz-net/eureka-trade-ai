const VARIANTS = {
  paper: 'bg-badge-paper-bg text-badge-paper-fg',
  real: 'bg-badge-real-bg text-badge-real-fg',
  success: 'bg-badge-success-bg text-badge-success-fg',
  warning: 'bg-badge-warning-bg text-badge-warning-fg',
  neutral: 'bg-badge-neutral-bg text-badge-neutral-fg',
} as const;

export type BadgeVariant = keyof typeof VARIANTS;

/** 261221-site-comercial U4: the small badge of the canvas, with the badge colors of the theme of the app. */
export function Badge({ variant, children }: { variant: BadgeVariant; children: string }) {
  return (
    <span
      className={`inline-block rounded-sm px-2 py-0.5 text-[12px] font-semibold whitespace-nowrap ${VARIANTS[variant]}`}
    >
      {children}
    </span>
  );
}
