import { render, screen } from '@testing-library/react';
import {
  fullInstantText,
  RelativeTime,
  relativeTimeText,
} from '@/components/ui/canvas/relative-time';

/**
 * 261216-web-canvas-fidelity U2 (BR2.9; Q4): the relative time of the column "Última ordem", only in apps/web. The clock
 * is injected; nothing reads the wall clock.
 */
const NOW = new Date('2026-12-17T15:00:00Z');

describe('relativeTimeText', () => {
  it('is "agora" under one minute', () => {
    expect(relativeTimeText('2026-12-17T14:59:30Z', NOW)).toBe('agora');
  });

  it('counts the minutes under one hour, without the final point of the short style', () => {
    expect(relativeTimeText('2026-12-17T14:56:00Z', NOW)).toBe('há 4 min');
    expect(relativeTimeText('2026-12-17T14:48:00Z', NOW)).toBe('há 12 min');
  });

  it('counts the hours under one day', () => {
    expect(relativeTimeText('2026-12-17T14:00:00Z', NOW)).toBe('há 1 h');
  });

  it('says "ontem" for one day and counts the days after it', () => {
    expect(relativeTimeText('2026-12-16T13:00:00Z', NOW)).toBe('ontem');
    expect(relativeTimeText('2026-12-14T15:00:00Z', NOW)).toBe('há 3 dias');
  });

  it('never goes into the future: an instant after the clock is "agora"', () => {
    expect(relativeTimeText('2026-12-17T15:02:00Z', NOW)).toBe('agora');
  });
});

describe('RelativeTime', () => {
  it('is a <time> with the UTC instant in dateTime and the relative text', () => {
    render(
      <RelativeTime
        iso="2026-12-17T14:56:00Z"
        now={NOW}
        timeZone="America/Sao_Paulo"
        label={(relative, full) => `Última ordem ${relative}, em ${full}`}
        testId="when"
      />,
    );

    const time = screen.getByTestId('when');
    expect(time.tagName).toBe('TIME');
    expect(time).toHaveAttribute('datetime', '2026-12-17T14:56:00Z');
    expect(time).toHaveTextContent('há 4 min');
  });

  it('puts the full instant in the time zone of the person in the title and in the accessible name', () => {
    render(
      <RelativeTime
        iso="2026-12-17T14:56:00Z"
        now={NOW}
        timeZone="America/Sao_Paulo"
        label={(relative, full) => `Última ordem ${relative}, em ${full}`}
        testId="when"
      />,
    );

    const full = fullInstantText('2026-12-17T14:56:00Z', 'America/Sao_Paulo');
    expect(full).toContain('11:56');
    expect(screen.getByTestId('when')).toHaveAttribute('title', full);
    expect(screen.getByTestId('when')).toHaveAttribute(
      'aria-label',
      `Última ordem há 4 min, em ${full}`,
    );
  });

  it('has no style attribute', () => {
    render(
      <RelativeTime
        iso="2026-12-16T13:00:00Z"
        now={NOW}
        label={(relative) => relative}
        testId="when"
      />,
    );

    expect(screen.getByTestId('when').outerHTML).not.toContain('style=');
    expect(screen.getByTestId('when')).toHaveTextContent('ontem');
  });
});
