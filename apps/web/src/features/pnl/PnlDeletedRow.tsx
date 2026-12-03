import { formatInstant } from '@/lib/format/format';
import { deletionMessages } from '@/features/bots/deletion-messages';

const text = deletionMessages.pnl;

/**
 * 261201-bot-delete-discovery U2, M8 (BR6.1; AC3.1.1, AC3.1.4; interaction-spec.md C8): the name cell of a bot in the
 * lines by bot of the P&L. A deleted bot keeps its line in its own mode, with "Excluído" and the date in the person's
 * time zone, in text (never a color alone), without any link, and its accessible name is "<nome>, excluído".
 */
export function PnlBotNameCell({
  name,
  deletedAt,
  timeZone,
  testId,
}: {
  name: string;
  deletedAt?: string | null;
  timeZone?: string;
  testId: string;
}) {
  if (!deletedAt) {
    return (
      <th scope="row" data-testid={testId}>
        {name}
      </th>
    );
  }
  return (
    <th scope="row" data-testid={testId} data-deleted="true" aria-label={text.accessibleName(name)}>
      {name}{' '}
      <span className="muted" data-testid={`${testId}-deleted`}>
        {text.deleted(formatInstant(deletedAt, timeZone))}
      </span>
    </th>
  );
}
