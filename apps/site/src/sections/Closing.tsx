import { primaryPill } from '@/components/pill';
import { FaqAccordion } from '@/features/faq/FaqAccordion';
import { INVITE_ID } from '@/features/invite/ids';
import { FAQ_ISLAND, FINAL_INVITE_LINK } from '@/islands';
import { messages } from '@/lib/i18n/messages';
import { FRAME, SECTION_TITLE } from '@/sections/layout';
import { QUESTIONS_ID } from '@/sections/section-links';

/**
 * 261221-site-comercial U4 (T9, F3): the questions. Unlike the other islands, this one stays visible without
 * JavaScript, because the build writes every answer open and no button.
 */
export function Questions() {
  return (
    <section
      id={QUESTIONS_ID}
      aria-labelledby="faq-title"
      className="border-t border-border bg-card"
    >
      <div className="mx-auto flex max-w-questions flex-col gap-8 px-4 py-24 min-[480px]:px-6">
        <h2 id="faq-title" className={`${SECTION_TITLE} text-center`}>
          {messages.faq.title}
        </h2>
        <div data-island={FAQ_ISLAND}>
          <FaqAccordion items={messages.faq.items} />
        </div>
      </div>
    </section>
  );
}

/** The final call: its "Pedir convite" leads to the same field as the one of the header (F2). */
export function FinalCall() {
  const { title, text, askInvite } = messages.finalCall;
  return (
    <section aria-labelledby="cta-title">
      <div className={`${FRAME} py-22`}>
        <div className="flex flex-col items-center gap-4.5 rounded-[28px] bg-hero px-6 py-14 text-center min-[480px]:px-10">
          <h2
            id="cta-title"
            className="max-w-[680px] text-[clamp(28px,3.4vw,40px)] leading-[1.1] font-bold tracking-[-0.03em]"
          >
            {title}
          </h2>
          <p className="max-w-[560px] text-[17px] text-text-secondary">{text}</p>
          <a
            href={`#${INVITE_ID}`}
            className={primaryPill('min-h-13 px-7 text-[16px]')}
            data-ask-invite=""
            data-testid={FINAL_INVITE_LINK}
          >
            {askInvite}
          </a>
        </div>
      </div>
    </section>
  );
}
