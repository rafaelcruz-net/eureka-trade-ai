/**
 * 261221-site-comercial U4 (T2, T5): what the sections share. The arrangement of the canvas starts at 1120 px; from 640
 * to 1119 px the grids have 2 columns, and below that, 1. The side margin is 24 px, and 16 px below 480 px.
 */
export const FRAME = 'mx-auto max-w-site px-4 min-[480px]:px-6';
export const TWO_COLUMNS = 'grid grid-cols-1 min-[640px]:grid-cols-2';
export const FOUR_COLUMNS = `${TWO_COLUMNS} min-[1120px]:grid-cols-4`;
export const THREE_COLUMNS = `${TWO_COLUMNS} min-[1120px]:grid-cols-3`;
export const SECTION_TITLE =
  'text-[clamp(30px,3.6vw,44px)] leading-[1.1] font-bold tracking-[-0.03em]';

export interface SectionOpeningProps {
  /** The `id` the section names in `aria-labelledby`. */
  titleId: string;
  label: string;
  title: string;
  text?: string;
  /** `band` is the dark strip of "Segurança", with colors of its own in both themes. */
  tone?: 'page' | 'band';
  /** Between the three texts; the canvas has 16 px only in "Simulado e real". */
  gap?: 'gap-3.5' | 'gap-4';
}

const TONES = {
  page: {
    width: 'max-w-section-text',
    label: 'text-primary',
    text: 'text-text-secondary',
  },
  band: {
    width: 'max-w-[760px]',
    label: 'text-site-band-accent',
    text: 'text-site-band-text-2',
  },
} as const;

/** The opening of a section: the label, the only h2 and, in some, a text. */
export function SectionOpening({
  titleId,
  label,
  title,
  text,
  tone = 'page',
  gap = 'gap-3.5',
}: SectionOpeningProps) {
  const colors = TONES[tone];
  return (
    <div className={`flex flex-col ${gap} ${colors.width}`}>
      <span className={`text-[13px] font-bold tracking-[0.06em] uppercase ${colors.label}`}>
        {label}
      </span>
      <h2 id={titleId} className={SECTION_TITLE}>
        {title}
      </h2>
      {text !== undefined && <p className={`text-[17px] ${colors.text}`}>{text}</p>}
    </div>
  );
}
