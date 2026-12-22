/** Instants travel in UTC and are shown in the time zone of the browser (project.md). */
export function browserTimeZone(): string {
  return Intl.DateTimeFormat().resolvedOptions().timeZone;
}

/** dd/mm/aaaa hh:mm in the given time zone. */
export function dateTime(instant: string, timeZone: string): string {
  return new Intl.DateTimeFormat('pt-BR', {
    timeZone,
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(new Date(instant));
}

/** dd/mm/aaaa in the given time zone. */
export function day(instant: string, timeZone: string): string {
  return new Intl.DateTimeFormat('pt-BR', {
    timeZone,
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(new Date(instant));
}

/** hh:mm in the given time zone. */
export function time(instant: string, timeZone: string): string {
  return new Intl.DateTimeFormat('pt-BR', {
    timeZone,
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(new Date(instant));
}

const INTEGER = new Intl.NumberFormat('pt-BR');

/** Counts are integers (no money in the administrator app). */
export function count(value: number): string {
  return INTEGER.format(value);
}

/**
 * A text that came from a person, for the screen only: each control, formatting (direction, zero width) or broken
 * character is shown as "\uFFFD", so no text passes for another (261221-site-comercial U3, BR1.5).
 */
export function visibleText(text: string): string {
  return text.replace(/[\p{Cc}\p{Cf}\p{Cs}\p{Zl}\p{Zp}]/gu, '\uFFFD');
}

/** Characters as the server counts them: code points. */
export function codePoints(text: string): number {
  return Array.from(text).length;
}
