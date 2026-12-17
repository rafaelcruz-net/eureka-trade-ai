import type { TokenTrend } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { Sparkline } from '@/components/charts/Sparkline';

const text = messages.scanner;

/** The state of the read of the trend of the page, as one cell sees it. */
export type TrendCellState = 'loading' | 'ready' | 'error';

/**
 * 261211-canvas-charts U2 (C3, C7; BR2.4, BR4.1, BR4.3, BR4.4): the column "Tendência". While the trend is read, the
 * loading phrase of the catalog; on a failure "—" (the notice above the table says what happened; a failure is never
 * the unknown); a trend with points is the Sparkline with the direction only for screen readers; a trend without any
 * point is, since 261216-web-canvas-fidelity U2, the flat line of the board with "desconhecido" for screen readers.
 * The cell is never empty and takes no focus.
 * `data-state` is `loading`, `ready`, `none` or `error`.
 */
export function TrendCell({
  state,
  trend,
  asOf,
  testId,
}: {
  state: TrendCellState;
  trend?: TokenTrend;
  asOf?: string;
  testId: string;
}) {
  if (state === 'loading') {
    return (
      <span
        className="text-xs whitespace-nowrap text-muted-foreground"
        data-testid={testId}
        data-state="loading"
      >
        {text.trendLoading}
      </span>
    );
  }
  if (state === 'error') {
    return (
      <span className="text-muted-foreground" data-testid={testId} data-state="error">
        {text.trendFailed}
      </span>
    );
  }
  if (!trend || trend.points.length === 0) {
    // 261216-web-canvas-fidelity U2 (BR2.12; board Scanner): a trend without points is the flat line of the board in
    // the flat color of the theme, and "desconhecido" for screen readers; never a line that invents a direction.
    return (
      <span className="inline-flex items-center" data-testid={testId} data-state="none">
        <svg
          aria-hidden="true"
          viewBox="0 0 96 28"
          width={96}
          height={28}
          className="block shrink-0"
        >
          <path
            d="M2 14 L94 14"
            className="fill-none stroke-trend-flat"
            strokeWidth={1.8}
            strokeLinecap="round"
          />
        </svg>
        <span className="sr-only">{text.unknown}</span>
      </span>
    );
  }
  return (
    <span className="inline-flex" data-testid={testId} data-state="ready">
      <Sparkline
        state="ready"
        points={trend.points}
        direction={trend.direction}
        directionText={
          text.trendDirection[trend.direction] ?? text.trendDirection.INSUFFICIENT ?? ''
        }
        endAt={asOf}
      />
    </span>
  );
}
