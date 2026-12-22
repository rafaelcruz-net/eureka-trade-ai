import { BrandMark } from '@/components/BrandMark';
import { messages } from '@/lib/i18n/messages';
import { FRAME, TWO_COLUMNS } from '@/sections/layout';
import { SECTION_LINKS } from '@/sections/section-links';

const text = messages.footer;

/** The app has no page for the risk notice alone: it is a section of the page of the terms (F5, D11). */
const RISK_PATH = '/termos#legal-risk-heading';

interface FooterLink {
  href: string;
  name: string;
  text: string;
}

/** A column of links: at least 44 px high below 1120 px, for the touch (T11, D10); as in the canvas from there on. */
function Links({ links }: { links: ReadonlyArray<FooterLink> }) {
  return links.map((link) => (
    <a
      key={link.name}
      href={link.href}
      className="flex min-h-11 items-center text-text-secondary no-underline [overflow-wrap:anywhere] min-[1120px]:min-h-0"
      data-testid={`site-footer-${link.name}`}
    >
      {link.text}
    </a>
  ));
}

const COLUMN = 'flex min-w-0 flex-col text-[14px] min-[1120px]:gap-2';
const COLUMN_TITLE = 'font-bold';

/** 261221-site-comercial U4 (T1, T5, T11, F5): the footer, with the three legal pages of the app and the contact. */
export function Footer({ appOrigin }: { appOrigin: string }) {
  const product = SECTION_LINKS.map((link) => ({ ...link, href: `#${link.id}` }));
  const legal = [
    { name: 'terms', href: `${appOrigin}/termos`, text: text.terms },
    { name: 'privacy', href: `${appOrigin}/privacidade`, text: text.privacy },
    { name: 'risk', href: `${appOrigin}${RISK_PATH}`, text: text.riskNotice },
  ];
  const contact = [{ name: 'contact', href: `mailto:${text.email}`, text: text.email }];
  return (
    <footer className="border-t border-border bg-card" data-testid="site-footer">
      <div className={`${FRAME} flex flex-col gap-9 pt-14 pb-10`}>
        <div className={`${TWO_COLUMNS} gap-10 min-[1120px]:flex`}>
          <div className="flex min-w-0 flex-col gap-3 min-[1120px]:flex-[2_1_280px]">
            <span className="inline-flex items-center gap-2.5">
              <BrandMark className="size-8 rounded-[10px]" />
              <span className="text-[17px] font-bold">{messages.app.name}</span>
            </span>
            <p className="max-w-[340px] text-[14px] text-muted-foreground">{text.description}</p>
          </div>
          <nav aria-label={text.product} className={`${COLUMN} min-[1120px]:flex-[1_1_160px]`}>
            <span className={COLUMN_TITLE}>{text.product}</span>
            <Links links={product} />
          </nav>
          <nav aria-label={text.legal} className={`${COLUMN} min-[1120px]:flex-[1_1_160px]`}>
            <span className={COLUMN_TITLE}>{text.legal}</span>
            <Links links={legal} />
          </nav>
          <div className={`${COLUMN} min-[1120px]:flex-[1_1_200px]`}>
            <span className={COLUMN_TITLE}>{text.contact}</span>
            <Links links={contact} />
          </div>
        </div>
        <p
          className="border-t border-border pt-6 text-[13px] text-muted-foreground"
          data-testid="site-footer-risk-text"
        >
          {text.risk}
        </p>
        <p className="text-[13px] text-muted-foreground">{text.company}</p>
      </div>
    </footer>
  );
}
