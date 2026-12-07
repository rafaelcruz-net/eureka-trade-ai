import Link from 'next/link';
import { noticeClasses, sectionTitleClasses } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { deletionMessages } from '@/features/bots/deletion-messages';

const text = deletionMessages.notFoundScreen;

/**
 * 261201-bot-delete-discovery U2, M11 (BR7.4; FR6.11, FR9.1): every 404 of the screen of a bot (a deleted bot, a bot
 * of another account or an id that never existed) shows only these sentences and the way back to the list: no data of
 * the bot, and the same screen in every case.
 *
 * 261206-frontend-redesign U2 (BR2.13): the same sentences with the look of the notices of the theme.
 */
export function BotNotFound() {
  return (
    <div role="alert" className={noticeClasses('default', 'max-w-2xl')} data-testid="bot-not-found">
      <h2 data-testid="bot-not-found-title" className={sectionTitleClasses}>
        {text.title}
      </h2>
      <p>{text.body}</p>
      <Link
        href="/bots"
        data-testid="bot-not-found-back"
        className={buttonVariants({ variant: 'outline' })}
      >
        {text.back}
      </Link>
    </div>
  );
}
