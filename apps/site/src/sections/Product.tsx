import { CanvasIcon, type CanvasIconName } from '@/components/CanvasIcon';
import { messages } from '@/lib/i18n/messages';
import { FOUR_COLUMNS, FRAME, SectionOpening, THREE_COLUMNS } from '@/sections/layout';
import { FEATURES_ID, HOW_ID } from '@/sections/section-links';

/**
 * 261221-site-comercial U4 (T1 to T5): what the product is: "Em resumo", "Funcionalidades" and "Como funciona". Plain
 * HTML, never in the script of the browser.
 */
interface Item {
  title: string;
  text: string;
}

const SUMMARY: ReadonlyArray<Item & { icon: CanvasIconName }> = [
  { icon: 'wallet', ...messages.summary.signIn },
  { icon: 'dollar', ...messages.summary.paper },
  { icon: 'apart', ...messages.summary.real },
  { icon: 'withdrawal', ...messages.summary.withdrawal },
];

/** "Em resumo" has no visible title, only a name for the screen reader (T2). */
export function Summary() {
  return (
    <section
      aria-label={messages.summary.name}
      className="border-b border-border bg-card"
      data-testid="site-summary"
    >
      <ul className={`${FRAME} ${FOUR_COLUMNS} gap-6 py-8`}>
        {SUMMARY.map(({ icon, title, text }) => (
          <li key={title} className="flex items-start gap-3.5">
            <CanvasIcon name={icon} className="flex-none text-primary" />
            <span>
              <strong className="block font-bold">{title}</strong>
              <span className="text-[14px] text-muted-foreground">{text}</span>
            </span>
          </li>
        ))}
      </ul>
    </section>
  );
}

const PAPER_TILE = 'bg-badge-paper-bg text-primary';
const REAL_TILE = 'bg-badge-real-bg text-badge-real-fg';

const FEATURES: ReadonlyArray<Item & { icon: CanvasIconName; tile: string }> = [
  { icon: 'search', tile: PAPER_TILE, ...messages.features.scanner },
  { icon: 'compass', tile: PAPER_TILE, ...messages.features.discovery },
  { icon: 'bot', tile: PAPER_TILE, ...messages.features.paperBots },
  { icon: 'openWallet', tile: REAL_TILE, ...messages.features.realBots },
  { icon: 'chart', tile: PAPER_TILE, ...messages.features.pnl },
  { icon: 'limit', tile: PAPER_TILE, ...messages.features.risk },
];

export function Features() {
  const { label, title, text } = messages.features;
  return (
    <section id={FEATURES_ID} aria-labelledby="feat-title">
      <div className={`${FRAME} flex flex-col gap-12 py-24`}>
        <SectionOpening titleId="feat-title" label={label} title={title} text={text} />
        <div className={`${THREE_COLUMNS} gap-5`}>
          {FEATURES.map((card) => (
            <article
              key={card.title}
              className="flex flex-col gap-3 rounded-lg border border-border bg-card p-7"
            >
              <span
                className={`inline-flex size-12 items-center justify-center rounded-inner ${card.tile}`}
              >
                <CanvasIcon name={card.icon} />
              </span>
              <h3 className="text-[19px] font-bold">{card.title}</h3>
              <p className="text-text-secondary">{card.text}</p>
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}

const PAPER_STEP = 'bg-primary';
/** The fourth step is the one of REAL, with its color. */
const REAL_STEP = 'bg-badge-real-fg';

const STEPS: ReadonlyArray<Item & { color: string }> = [
  { color: PAPER_STEP, ...messages.how.signIn },
  { color: PAPER_STEP, ...messages.how.explore },
  { color: PAPER_STEP, ...messages.how.paper },
  { color: REAL_STEP, ...messages.how.real },
];

export function HowItWorks() {
  const { label, title } = messages.how;
  return (
    <section
      id={HOW_ID}
      aria-labelledby="how-title"
      className="border-y border-border bg-card"
      data-testid="site-how"
    >
      <div className={`${FRAME} flex flex-col gap-12 py-24`}>
        <SectionOpening titleId="how-title" label={label} title={title} />
        <ol className={`${FOUR_COLUMNS} gap-5`}>
          {STEPS.map((step, index) => (
            <li key={step.title} className="flex flex-col gap-3 rounded-lg bg-background p-6">
              <span
                className={`inline-flex size-10 items-center justify-center rounded-full font-bold text-primary-foreground ${step.color}`}
              >
                {index + 1}
              </span>
              <h3 className="text-[17px] font-bold">{step.title}</h3>
              <p className="text-[14px] text-text-secondary">{step.text}</p>
            </li>
          ))}
        </ol>
      </div>
    </section>
  );
}
