'use client';

import type { BotDetail } from '@/lib/api/guest-api';
import { abbreviateMint } from '@/lib/format/format';
import { RuleChip, ruleChipListClasses } from '@/components/ui/canvas/rule-chip';
import { botMessages } from '@/features/bots/messages';
import { DefaultFilterView, FilterRuleList, kindOf } from '@/features/bots/SelectionStep';
import type { FilterLoad } from '@/features/bots/useDefaultFilter';

const text = botMessages.discovery;
const LINE = 'my-0 text-support text-muted-foreground';

/**
 * The filter in use on the bot screen (261201-bot-delete-discovery U1; US1.2; BR1.5, BR5.1, BR5.3): in DISCOVERY,
 * the version of the default filter and its rules (loading and error with "Tentar de novo" are distinct states); with
 * its own filters, the rules of the bot in the fixed order; with chosen tokens, the mints.
 *
 * 261216-web-canvas-fidelity U3 (BR3.12; Q4, D3-3; board WebBot "Filtros em uso"): the content of the card of the
 * screen (which carries the h2): the line of the kind and of the version (13 px, muted) and EVERY rule as a chip of the
 * canvas, not only the four of the example of the board.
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
    <div data-testid="bot-filter" className="grid min-w-0 gap-3">
      {kind === 'DISCOVERY' && (
        <DefaultFilterView
          load={filter}
          onRetry={onRetry}
          testId="bot-filter-default"
          versionLine={botMessages.detailCanvas.defaultFilterLine}
        />
      )}
      {kind === 'CUSTOM_RULES' && (
        <>
          <p className={LINE} data-testid="bot-filter-own">
            {text.ownFilters}
          </p>
          <FilterRuleList rules={bot.tokenSelection.rules ?? []} testId="bot-filter-rules" />
        </>
      )}
      {kind === 'TOKENS' && (
        <>
          <p className={LINE}>{text.chosenTokens}</p>
          <ul data-testid="bot-filter-tokens" className={ruleChipListClasses}>
            {(bot.tokenSelection.tokens ?? []).map((token) => (
              <RuleChip key={token.mint} title={token.mint} className="font-mono">
                {abbreviateMint(token.mint)}
              </RuleChip>
            ))}
          </ul>
          {(bot.tokenSelection.rules ?? []).length > 0 && (
            <FilterRuleList rules={bot.tokenSelection.rules ?? []} testId="bot-filter-rules" />
          )}
        </>
      )}
    </div>
  );
}
