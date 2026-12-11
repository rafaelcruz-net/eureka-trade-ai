import type { BotState } from '@/lib/api/guest-api';
import { Badge, type BadgeVariant } from '@/components/ui/badge';
import { stateText } from '@/features/bots/states';

/**
 * 261210-restyle-v2 U2 (BR1.2; US2.1): one fixed variant of the badge per state of the bot, each color with one meaning
 * in the whole site. A new state of the contract without an entry fails `tsc`.
 */
export const BOT_STATE_VARIANTS: Record<BotState, BadgeVariant> = {
  DRAFT: 'neutral',
  VALIDATED: 'neutral',
  ACTIVE: 'success',
  PAUSED: 'warning',
  CLOSING_PENDING: 'warning',
  STOPPED: 'neutral',
};

/** The variant of a state; a deleted bot and a value outside the map are neutral (BR1.2). */
export function botStateVariant(state: string, deleted = false): BadgeVariant {
  if (deleted) {
    return 'neutral';
  }
  return BOT_STATE_VARIANTS[state as BotState] ?? 'neutral';
}

/**
 * 261210-restyle-v2 U2 (BR1.1, BR1.2): the state of a bot in a badge. The only child is the text of the catalog
 * (`stateText`), with no prefix, icon or reason, and the badge carries the test id of today (`bots-state-<id>` in the
 * list, `bot-state` in the detail), so the specs that read it with an exact text keep passing.
 */
export function BotStateBadge({
  state,
  deleted = false,
  testId,
  size = 'default',
  className,
}: {
  state: BotState;
  deleted?: boolean;
  testId?: string;
  /** `highlight` for the state in the header of the bot screen (W7), `default` in the list. */
  size?: 'default' | 'highlight';
  className?: string;
}) {
  return (
    <Badge
      variant={botStateVariant(state, deleted)}
      size={size}
      data-testid={testId}
      className={className}
    >
      {stateText(state)}
    </Badge>
  );
}
