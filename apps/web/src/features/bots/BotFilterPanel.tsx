'use client';

import type { BotDetail } from '@/lib/api/guest-api';
import { abbreviateMint } from '@/lib/format/format';
import { subTitleClasses } from '@/components/screen-classes';
import { botMessages } from '@/features/bots/messages';
import { DefaultFilterView, FilterRuleList, kindOf } from '@/features/bots/SelectionStep';
import type { FilterLoad } from '@/features/bots/useDefaultFilter';

const text = botMessages.discovery;

/**
 * The filter in use on the bot screen (261201-bot-delete-discovery U1; US1.2; BR1.5, BR5.1, BR5.3): in DISCOVERY,
 * "Filtro padrão (versão N)" and the five rules of the version in force (loading and error with "Tentar de novo" are
 * distinct states); with its own filters, the rules of the bot in the fixed order; with chosen tokens, the mints.
 */
export function BotFilterPanel({
  bot,
  filter,
  onRetry,
}: {
  bot: BotDetail;
  filter: FilterLoad;
  onRetry: () => void;
}) {
  const kind = kindOf(bot.tokenSelection);
  return (
    // 261206-frontend-redesign U2 (W7; BR2.3): a block of the part "Filtros e último ciclo", so its title is an h3.
    // 261210-restyle-v2 U2 (W7; BR2.1): the filters in use in an inner card of WebBot.
    <section
      aria-labelledby="bot-filter-title"
      data-testid="bot-filter"
      className="grid gap-2 rounded-md border border-border p-4"
    >
      <h3 id="bot-filter-title" className={subTitleClasses}>
        {text.kinds[kind]}
      </h3>
      {kind === 'DISCOVERY' && (
        <DefaultFilterView load={filter} onRetry={onRetry} testId="bot-filter-default" />
      )}
      {kind === 'CUSTOM_RULES' && (
        <>
          <p data-testid="bot-filter-own">{text.ownFilters}</p>
          <FilterRuleList rules={bot.tokenSelection.rules ?? []} testId="bot-filter-rules" />
        </>
      )}
      {kind === 'TOKENS' && (
        <>
          <p>{text.chosenTokens}</p>
          <ul
            data-testid="bot-filter-tokens"
            className="my-0 grid list-disc gap-1 pl-5 font-mono text-sm"
          >
            {(bot.tokenSelection.tokens ?? []).map((token) => (
              <li key={token.mint} title={token.mint}>
                {abbreviateMint(token.mint)}
              </li>
            ))}
          </ul>
          {(bot.tokenSelection.rules ?? []).length > 0 && (
            <FilterRuleList rules={bot.tokenSelection.rules ?? []} testId="bot-filter-rules" />
          )}
        </>
      )}
    </section>
  );
}
