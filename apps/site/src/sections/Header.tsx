import { BrandMark } from '@/components/BrandMark';
import { ThemeToggle } from '@/components/ThemeToggle';
import { outlinePill, primaryPill } from '@/components/pill';
import { INVITE_ID } from '@/features/invite/ids';
import { INVITE_LINK, THEME_ISLAND } from '@/islands';
import { messages } from '@/lib/i18n/messages';
import { SECTION_LINKS } from '@/sections/section-links';

const TOP_ID = 'topo';

/** The four links to the sections, only from 1120 px on, where the whole header fits in one line (T5). */
function SectionNav() {
  return (
    <nav aria-label={messages.header.sections} className="hidden gap-1 min-[1120px]:flex">
      {SECTION_LINKS.map(({ id, name, text }) => (
        <a
          key={id}
          href={`#${id}`}
          className="inline-flex min-h-11 items-center rounded-full px-3 text-[14px] font-semibold whitespace-nowrap text-text-secondary no-underline"
          data-testid={`site-nav-${name}`}
        >
          {text}
        </a>
      ))}
    </nav>
  );
}

/** 261221-site-comercial U1, with the links to the sections of U4: the header of the page. */
export function Header({ appOrigin }: { appOrigin: string }) {
  return (
    <header id={TOP_ID} className="border-b border-border bg-card">
      <div className="mx-auto flex max-w-site flex-wrap items-center gap-x-7 gap-y-4 px-4 py-3.5 min-[480px]:px-6">
        <a
          href={`#${TOP_ID}`}
          className="inline-flex min-h-11 items-center gap-2.5 text-foreground no-underline"
          data-testid="site-brand"
        >
          <BrandMark className="size-9 rounded-logo" />
          <span className="text-[18px] font-bold tracking-[-0.01em]">{messages.app.name}</span>
        </a>
        <SectionNav />
        <div className="ml-auto flex flex-wrap items-center gap-2 min-[480px]:gap-2.5">
          <div data-island={THEME_ISLAND} className="contents noscript:hidden">
            <ThemeToggle />
          </div>
          <a
            href={`${appOrigin}/entrar`}
            className={outlinePill('min-h-11 px-4.5 text-sm')}
            data-testid="site-sign-in"
          >
            {messages.header.signIn}
          </a>
          <a
            href={`#${INVITE_ID}`}
            className={primaryPill('min-h-11 px-5 text-sm')}
            data-ask-invite=""
            data-testid={INVITE_LINK}
          >
            {messages.header.askInvite}
          </a>
        </div>
      </div>
    </header>
  );
}
