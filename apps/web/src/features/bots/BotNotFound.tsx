import Link from 'next/link';
import { deletionMessages } from '@/features/bots/deletion-messages';

const text = deletionMessages.notFoundScreen;

/**
 * 261201-bot-delete-discovery U2, M11 (BR7.4; FR6.11, FR9.1): every 404 of the screen of a bot (a deleted bot, a bot
 * of another account or an id that never existed) shows only these sentences and the way back to the list: no data of
 * the bot, and the same screen in every case.
 */
export function BotNotFound() {
  return (
    <div role="alert" className="notice" data-testid="bot-not-found">
      <h2 data-testid="bot-not-found-title">{text.title}</h2>
      <p>{text.body}</p>
      <Link href="/bots" data-testid="bot-not-found-back">
        {text.back}
      </Link>
    </div>
  );
}
