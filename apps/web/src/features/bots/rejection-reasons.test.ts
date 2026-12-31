import type { components } from '@/lib/api/schema';
import { botMessages } from './messages';

const REJECTION_TEXTS = botMessages.detail.rejectionReasons;

type Reason = components['schemas']['OrderRejection']['reasons'][number];

/** The type check fails here when the contract gains a reason that this list, and so the catalogue, does not have. */
const REASONS: Record<Reason, true> = {
  ORDER_SIZE: true,
  TOKEN_EXPOSURE: true,
  TOTAL_EXPOSURE: true,
  SLIPPAGE: true,
  MIN_LIQUIDITY: true,
  STALE_DATA: true,
  INTERVAL: true,
  DUPLICATE: true,
  INSUFFICIENT_PAPER_BALANCE: true,
  DAILY_LOSS: true,
  DRAWDOWN: true,
  ACCOUNT_RESTRICTED: true,
};

describe('the text of each reason of a refused order (261229-cadastro-usuario U4)', () => {
  it('exists for every reason of the contract, and for no other', () => {
    expect(Object.keys(REJECTION_TEXTS).sort()).toEqual(Object.keys(REASONS).sort());
    Object.values(REJECTION_TEXTS).forEach((text) => expect(text.trim()).not.toBe(''));
  });

  it('says that the account has a restriction, without the reason of the registration', () => {
    expect(REJECTION_TEXTS.ACCOUNT_RESTRICTED).toBe('conta com restrição');
  });
});
