import type { ReactNode } from 'react';
import { Badge, type BadgeVariant } from '@/components/Badge';
import { CanvasIcon } from '@/components/CanvasIcon';
import { messages } from '@/lib/i18n/messages';
import { FRAME, SectionOpening } from '@/sections/layout';

const text = messages.modes;
const PROMISES = [text.notice, text.badge, text.history];

function Result({
  result,
  variant,
  children,
}: {
  result: { label: string; unit: string; value: string; note: string };
  variant: BadgeVariant;
  children?: ReactNode;
}) {
  return (
    <div className="flex flex-col gap-3.5 rounded-lg border border-border bg-card p-6">
      <div className="flex items-center justify-between gap-3">
        <span className="text-[15px] font-semibold text-text-secondary">{result.label}</span>
        <Badge variant={variant}>{result.unit}</Badge>
      </div>
      <span className="text-[34px] font-bold tracking-[-0.03em]">{result.value}</span>
      {children}
      <span className="text-[13px] text-muted-foreground">{result.note}</span>
    </div>
  );
}

/**
 * 261221-site-comercial U4 (T7; D7): one image for the screen reader, with made-up values: PAPER in US$ and REAL in
 * SOL, each in its block, never added up. The blocks are one above the other in every width, as in the canvas.
 */
function ModeResults() {
  const { image, paper, real } = text.results;
  return (
    <div role="img" aria-label={image} className="min-w-0 min-[1120px]:flex-[1_1_460px]">
      <div aria-hidden="true" className="flex flex-col gap-4">
        <Result result={paper} variant="paper">
          <svg
            viewBox="0 0 400 90"
            width="100%"
            height="90"
            preserveAspectRatio="none"
            className="text-primary"
          >
            <path
              d="M0 70 L40 64 L80 68 L120 52 L160 56 L200 40 L240 46 L280 30 L320 34 L360 20 L400 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="2.5"
              strokeLinejoin="round"
            />
          </svg>
        </Result>
        <Result result={real} variant="real" />
      </div>
    </div>
  );
}

/** "Simulado e real": the text at the left and the results at the right from 1120 px on, stacked below that (T5). */
export function Modes() {
  return (
    <section aria-labelledby="modes-title" data-testid="site-modes">
      <div
        className={`${FRAME} flex flex-col gap-14 py-24 min-[1120px]:flex-row min-[1120px]:items-center`}
      >
        <div className="flex min-w-0 flex-col gap-4 min-[1120px]:flex-[1_1_420px]">
          <SectionOpening
            titleId="modes-title"
            label={text.label}
            title={text.title}
            text={text.text}
            gap="gap-4"
          />
          <ul className="flex flex-col gap-2.5">
            {PROMISES.map((promise) => (
              <li key={promise} className="flex items-start gap-2.5">
                <CanvasIcon
                  name="check"
                  size={20}
                  strokeWidth={2}
                  className="mt-0.5 flex-none text-gain"
                />
                <span>{promise}</span>
              </li>
            ))}
          </ul>
        </div>
        <ModeResults />
      </div>
    </section>
  );
}
