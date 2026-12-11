import { Badge, type BadgeVariant } from '@/components/ui/badge';
import { formatSolAmount } from '@/features/real/money';
import { realMessages as text } from '@/features/real/messages';

/** interaction-spec.md OrderStateBadge: always text and icon, never color alone (BR8.4). */
const ICONS: Record<string, string> = {
  PROPOSED: '○',
  QUOTED: '◔',
  SIGNED: '◑',
  SENT: '◕',
  CONFIRMED: '✔',
  FAILED: '✖',
  AMBIGUOUS: '⟳',
  CANCELLED: '⊘',
};

/** The eight states of a REAL order of the catalog (`realMessages.orderStates`). */
export type OrderState =
  | 'PROPOSED'
  | 'QUOTED'
  | 'SIGNED'
  | 'SENT'
  | 'CONFIRMED'
  | 'FAILED'
  | 'AMBIGUOUS'
  | 'CANCELLED';

/**
 * 261210-restyle-v2 U3 (BR1.1): one fixed variant of the badge per state of a REAL order, each color with one meaning in
 * the whole site: done is `success`, failed is `error`, in progress or under check is `warning`, cancelled is `neutral`.
 * A state of the union without an entry fails `tsc`; a test keeps the keys equal to those of the catalog.
 */
export const ORDER_STATE_VARIANTS: Record<OrderState, BadgeVariant> = {
  PROPOSED: 'warning',
  QUOTED: 'warning',
  SIGNED: 'warning',
  SENT: 'warning',
  CONFIRMED: 'success',
  FAILED: 'error',
  AMBIGUOUS: 'warning',
  CANCELLED: 'neutral',
};

/** The variant of a state; a value outside the map is `neutral` (BR1.1). */
export function orderStateVariant(state: string): BadgeVariant {
  return Object.hasOwn(ORDER_STATE_VARIANTS, state)
    ? ORDER_STATE_VARIANTS[state as OrderState]
    : 'neutral';
}

/**
 * 261113-trading-real-bot U6 (BR8.4, AC4.1.2): the state of a REAL order. An ambiguous order is "Em conferência", with
 * the reserved amount when the screen knows it.
 *
 * 261206-frontend-redesign U3 (BR3.3): a Badge of the UI kit (never an Alert), with the same icon and text; a long
 * reserved amount wraps inside the cell or the card instead of widening it.
 *
 * 261210-restyle-v2 U3 (BR1.1, BR1.2): the variant comes from {@link ORDER_STATE_VARIANTS}; the hidden glyph, the text,
 * the reserved amount and the test id stay as they were, because Jest tests read them.
 */
export function OrderStateBadge({
  state,
  reservedLamports,
  testId,
}: {
  state: string;
  reservedLamports?: bigint;
  testId: string;
}) {
  return (
    <Badge variant={orderStateVariant(state)} className="whitespace-normal" data-testid={testId}>
      <span aria-hidden="true">{ICONS[state] ?? '•'} </span>
      {text.orderStates[state] ?? state}
      {state === 'AMBIGUOUS' && reservedLamports !== undefined && (
        <span className="font-normal">
          {' '}
          · {text.orders.reserved(formatSolAmount(reservedLamports))}
        </span>
      )}
    </Badge>
  );
}
