/**
 * 261216-web-canvas-fidelity U2 (BR2.9; Q4 of the functional design; board Main, column "Última ordem"): an instant as
 * relative time ("há 4 min", "há 1 h", "ontem"), a file of apps/web only. The element is a `<time>` with the instant in
 * UTC in `dateTime`; the full date and time in the time zone of the person go in the `title` (the hint of the mouse)
 * and in the accessible name, through the label the screen composes from its catalog. The texts are the ones of
 * `Intl.RelativeTimeFormat` of the browser; the clock is injected (`now`), never read here. No inline style.
 */
const MINUTE = 60_000;
const HOUR = 60 * MINUTE;
const DAY = 24 * HOUR;

/** The relative text of `iso` seen at `now`: "agora", "há 4 min", "há 1 h", "ontem", "há 3 dias". */
export function relativeTimeText(iso: string, now: Date, locale = 'pt-BR'): string {
  const elapsed = Math.max(0, now.getTime() - new Date(iso).getTime());
  const format = new Intl.RelativeTimeFormat(locale, { numeric: 'auto', style: 'short' });
  const text =
    elapsed < MINUTE
      ? format.format(0, 'second')
      : elapsed < HOUR
        ? format.format(-Math.floor(elapsed / MINUTE), 'minute')
        : elapsed < DAY
          ? format.format(-Math.floor(elapsed / HOUR), 'hour')
          : format.format(-Math.floor(elapsed / DAY), 'day');
  // The short style of pt-BR writes "há 4 min."; the canvas writes it without the final point.
  return text.replace(/\.$/, '');
}

/** The full date and time of `iso` in `timeZone` (the person's), for the hint and the accessible name. */
export function fullInstantText(iso: string, timeZone?: string, locale = 'pt-BR'): string {
  return new Intl.DateTimeFormat(locale, {
    dateStyle: 'short',
    timeStyle: 'short',
    ...(timeZone ? { timeZone } : {}),
  }).format(new Date(iso));
}

export type RelativeTimeProps = {
  /** The instant, in UTC (ISO 8601). */
  iso: string;
  now: Date;
  timeZone?: string;
  /** The accessible name from the catalog of the screen, given the relative text and the full instant. */
  label: (relative: string, full: string) => string;
  className?: string;
  testId?: string;
};

export function RelativeTime({ iso, now, timeZone, label, className, testId }: RelativeTimeProps) {
  const relative = relativeTimeText(iso, now);
  const full = fullInstantText(iso, timeZone);
  return (
    <time
      dateTime={iso}
      title={full}
      aria-label={label(relative, full)}
      data-slot="relative-time"
      data-testid={testId}
      className={className}
    >
      {relative}
    </time>
  );
}
