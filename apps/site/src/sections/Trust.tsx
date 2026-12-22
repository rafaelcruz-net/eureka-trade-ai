import { CanvasIcon, type CanvasIconName } from '@/components/CanvasIcon';
import { messages } from '@/lib/i18n/messages';
import { FOUR_COLUMNS, FRAME, SectionOpening } from '@/sections/layout';
import { SECURITY_ID } from '@/sections/section-links';

const SECURITY: ReadonlyArray<{ icon: CanvasIconName; title: string; text: string }> = [
  { icon: 'lock', ...messages.security.noKey },
  { icon: 'key', ...messages.security.vault },
  { icon: 'shield', ...messages.security.signing },
  { icon: 'withdrawal', ...messages.security.withdrawal },
];

/** 261221-site-comercial U4 (T1 to T5): the dark strip of "Segurança", with colors of its own in both themes. */
export function Security() {
  const { label, title, text } = messages.security;
  return (
    <section
      id={SECURITY_ID}
      aria-labelledby="sec-title"
      className="bg-site-band text-site-band-text"
      data-testid="site-security"
    >
      <div className={`${FRAME} flex flex-col gap-12 py-24`}>
        <SectionOpening titleId="sec-title" label={label} title={title} text={text} tone="band" />
        <div className={`${FOUR_COLUMNS} gap-5`}>
          {SECURITY.map((item) => (
            <div
              key={item.title}
              className="flex flex-col gap-2.5 rounded-lg border border-site-band-line p-6"
            >
              <CanvasIcon name={item.icon} size={28} className="flex-none text-site-band-accent" />
              <h3 className="text-[17px] font-bold">{item.title}</h3>
              <p className="text-[14px] text-site-band-text-2">{item.text}</p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}

const EASE = [
  messages.ease.install,
  messages.ease.portuguese,
  messages.ease.themes,
  messages.ease.honest,
];

/** "Facilidades". */
export function Ease() {
  const { label, title } = messages.ease;
  return (
    <section aria-labelledby="ease-title" data-testid="site-ease">
      <div className={`${FRAME} flex flex-col gap-10 py-24`}>
        <SectionOpening titleId="ease-title" label={label} title={title} />
        <div className={`${FOUR_COLUMNS} gap-4`}>
          {EASE.map((item) => (
            <div
              key={item.title}
              className="flex flex-col gap-2 rounded-lg border border-border bg-card p-5.5"
            >
              <h3 className="text-[16px] font-bold">{item.title}</h3>
              <p className="text-[14px] text-text-secondary">{item.text}</p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
