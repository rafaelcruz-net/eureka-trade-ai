import { useEffect, useState } from 'react';
import { messages } from '@/lib/i18n/messages';

export interface FaqItem {
  question: string;
  answer: string;
}

/** The same box for the title of the build and for the button, so the switch between them moves nothing. */
const QUESTION =
  'flex min-h-16 w-full items-center justify-between gap-4 px-1 py-4 text-left text-[17px] font-semibold';

/**
 * 261221-site-comercial U4 (F1, F3, T9; US1.4, US1.6): the questions, one open at a time.
 *
 * The generated HTML, and the first render in the browser, have every answer open and no button: that is the page
 * without JavaScript. The script of the site then turns the titles into buttons and leaves only `initiallyOpen` open. A
 * closed answer has `hidden`, and `aria-expanded` tells the screen reader. The state is not kept.
 */
export function FaqAccordion({
  items,
  initiallyOpen = 0,
}: {
  items: ReadonlyArray<FaqItem>;
  initiallyOpen?: number;
}) {
  const [active, setActive] = useState(false);
  const [open, setOpen] = useState<number | null>(initiallyOpen);

  useEffect(() => {
    setActive(true);
  }, []);

  return (
    <div className="flex flex-col border-t border-border" data-testid="faq">
      {items.map(({ question, answer }, index) => {
        const number = index + 1;
        const expanded = open === index;
        const answerId = `resposta-${number}`;
        return (
          <div key={question} className="border-b border-border">
            <h3>
              {active ? (
                <button
                  type="button"
                  aria-expanded={expanded}
                  aria-controls={answerId}
                  className={`${QUESTION} cursor-pointer`}
                  data-testid={`faq-question-${number}`}
                  onClick={() => setOpen(expanded ? null : index)}
                >
                  <span>{question}</span>
                  <span
                    aria-hidden="true"
                    className="flex-none text-[22px] font-normal text-muted-foreground"
                  >
                    {expanded ? messages.faq.openSign : messages.faq.closedSign}
                  </span>
                </button>
              ) : (
                <span className={QUESTION}>{question}</span>
              )}
            </h3>
            <p
              id={answerId}
              hidden={active && !expanded}
              className="px-1 pb-5 text-text-secondary"
              data-testid={`faq-answer-${number}`}
            >
              {answer}
            </p>
          </div>
        );
      })}
    </div>
  );
}
