import { INVITE_ID } from '@/features/invite/ids';
import { InviteForm } from '@/features/invite/InviteForm';
import { AppPreview } from '@/features/preview/AppPreview';
import { FORM_ISLAND } from '@/islands';
import { messages } from '@/lib/i18n/messages';
import { FRAME } from '@/sections/layout';

/**
 * 261221-site-comercial U1, with the preview of the app of U4: from 1120 px on, the text and the form at the left and
 * the preview at the right; below that, the preview comes under the form, in the whole width (T5).
 *
 * `#convite` is the block with the form and the sentence without JavaScript, once in the page (F2; R-01): the form is
 * hidden without a script, and a browser does not scroll to a hidden element.
 */
export function Hero({ apiOrigin, appOrigin }: { apiOrigin: string; appOrigin: string }) {
  return (
    <section aria-labelledby="hero-title" className="bg-hero">
      <div
        className={`${FRAME} flex flex-col gap-14 pt-20 pb-22 min-[1120px]:flex-row min-[1120px]:items-center`}
      >
        <div className="flex min-w-0 flex-col gap-6 min-[1120px]:flex-[1_1_480px]">
          <h1
            id="hero-title"
            className="m-0 text-[clamp(38px,5vw,60px)] leading-[1.06] font-bold tracking-[-0.035em]"
          >
            {messages.hero.title}
          </h1>
          <p className="m-0 max-w-hero-text text-[18px] text-text-secondary">
            {messages.hero.text}
          </p>
          <div id={INVITE_ID} data-testid="site-invite-place">
            <div data-island={FORM_ISLAND} data-api-origin={apiOrigin} className="noscript:hidden">
              <InviteForm apiOrigin={apiOrigin} />
            </div>
            <noscript>
              <p className="m-0 max-w-hero-text rounded-inner border border-border bg-card px-4 py-3.5 font-semibold text-text-secondary">
                {messages.invite.noScript}
              </p>
            </noscript>
          </div>
          <div className="flex max-w-hero-text flex-col gap-2 text-support text-muted-foreground">
            <p className="m-0">
              {messages.hero.policyBefore}
              <a
                href={`${appOrigin}/privacidade`}
                className="text-link underline hover:text-link-hover"
                data-testid="site-privacy-link"
              >
                {messages.hero.policyLink}
              </a>
              {messages.hero.policyAfter}
            </p>
            <p className="m-0">{messages.hero.risk}</p>
          </div>
        </div>
        <AppPreview />
      </div>
    </section>
  );
}
