import { formatInstant } from '@/lib/format/format';
import { Badge } from '@/components/ui/badge';
import { deletionMessages } from '@/features/bots/deletion-messages';

const text = deletionMessages.pnl;
const NAME_CELL = 'px-3 py-2 text-left align-middle font-medium [overflow-wrap:anywhere]';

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
  status,
}: {
  name: string;
  deletedAt?: string | null;
  timeZone?: string;
  testId: string;
  /** 261213-canvas-fidelity U3 (BR5.4): the state of the bot in text, below the name (the table has no column Estado). */
  status?: string;
}) {
  // 261206-frontend-redesign U2 (W8; BR2.7): the row header with the look of the Table cells; "Excluído" with its date
  // is a Badge of the theme, in text.
  if (!deletedAt) {
    return (
      <th scope="row" data-testid={testId} className={NAME_CELL}>
        {name}
        {status && (
          <span className="block text-xs font-normal text-muted-foreground">{status}</span>
        )}
      </th>
    );
  }
  return (
    <th
      scope="row"
      data-testid={testId}
      data-deleted="true"
      aria-label={text.accessibleName(name)}
      className={NAME_CELL}
    >
      {name}{' '}
      {/* 261210-restyle-v2 U2 (BR1.2, BR1.3): "Excluído" is a state without urgency: the neutral badge, wrapping its
          date at 360 px; data-deleted stays on the cell. */}
      <Badge
        variant="neutral"
        className="ml-1 font-normal whitespace-normal"
        data-testid={`${testId}-deleted`}
      >
        {text.deleted(formatInstant(deletedAt, timeZone))}
      </Badge>
    </th>
  );
}
