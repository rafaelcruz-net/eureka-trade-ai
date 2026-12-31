'use client';

import { useCallback, useEffect, useState } from 'react';
import type { GuestApi } from '@/lib/api/guest-api';
import { TriangleAlert } from 'lucide-react';
import { cn } from '@/lib/utils';
import { CardSection } from '@/components/ui/card';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { CanvasNotice } from '@/components/ui/canvas/notice';
import { actionsClasses } from '@/components/screen-classes';
import {
  realLargeTitleClasses,
  realNoteClasses,
  realPanelClasses,
  realValueClasses,
} from '@/features/real/components/real-classes';
import { useLiveChannel } from '@/features/live/LiveChannelProvider';
import { toRealError, type BotWallet, type RealReads } from '@/features/real/api';
import { formatToken } from '@/features/real/money';
import { realMessages as text } from '@/features/real/messages';
import { WithdrawCard, WithdrawPauseNotice } from '@/features/real/components/WithdrawCard';
import { RealArea } from '@/features/real/components/RealArea';

/** BR6.5: its place of today; the card that uses it moved. */
export { abbreviateAddress } from '@/features/real/components/WithdrawCard';

const copy = text.depositWithdraw;
/** The h2 of the cards Depositar and Sacar, in the size of WebRealSaque (22 px, 700). */
const cardTitleClasses = realLargeTitleClasses;
/** 261213-canvas-fidelity U4 (BR3.2, BR3.3): the notes of the cards, in 13 px in the muted color. */
const cardNoteClasses = realNoteClasses;

/**
 * 261113-trading-real-bot U6, R6 `/real/deposito-saque` (US2.2, US5.1, US5.2; BR1.4, BR6; S21 to S25, S42, S44;
 * U6-NFR4.4): the deposit address with "Copiar", and the withdrawal ALWAYS visible and enabled: with the kill switch, a
 * pause, the REAL off, no release, a divergence and without the new acceptance of the terms. It reads only the bot
 * wallet and the withdrawals, through the API without the handler of the reacceptance lock; nothing else can take it
 * down. The destination is always the registered main wallet, abbreviated, without any field to edit it.
 */
export function DepositWithdrawScreen({ newKey }: { newKey?: () => string }) {
  return (
    <RealArea
      origin="/real/deposito-saque"
      title={copy.title}
      titleId="real-deposit-title"
      withdrawal
    >
      {({ wallet, api, reads, reloadWallet }) => (
        <DepositWithdraw
          wallet={wallet}
          api={api}
          reads={reads}
          reloadWallet={reloadWallet}
          newKey={newKey}
        />
      )}
    </RealArea>
  );
}

function DepositWithdraw({
  wallet,
  api,
  reads,
  reloadWallet,
  newKey,
}: {
  wallet: BotWallet;
  api: GuestApi;
  reads: RealReads;
  reloadWallet: () => void;
  newKey?: () => string;
}) {
  const { markTermsPending } = useLiveChannel();
  const [termsPending, setTermsPending] = useState(false);
  const [copied, setCopied] = useState<string | null>(null);
  // The positions left after "Vender tudo e sacar" come from the P&L, as always here.
  const readRemaining = useCallback(
    async () =>
      (await reads.pnl()).positions.map(({ mint, baseUnits }) => ({
        mint,
        amount: formatToken(baseUnits, undefined),
      })),
    [reads],
  );

  // BR1.4, S42: a read that needs the new acceptance tells whether the band "Aceite os termos novos" shows; nothing
  // here depends on it, and its 403 never sends anyone to the new acceptance (the API without the handler).
  useEffect(() => {
    let active = true;
    api.getRealRelease().catch((failure: unknown) => {
      if (active && toRealError(failure).code === 'TERMS_REACCEPTANCE_REQUIRED') {
        setTermsPending(true);
        markTermsPending();
      }
    });
    return () => {
      active = false;
    };
  }, [api, markTermsPending]);

  async function copyAddress() {
    try {
      await navigator.clipboard.writeText(wallet.address);
      setCopied(text.copied);
    } catch {
      setCopied(text.copyFailed);
    }
  }

  return (
    <>
      {/* 261206-frontend-redesign U3 (BR3.3, BR3.4): the inline notices keep their <p role="status"> with the look of
          the Alert, an icon and the text; the withdrawal below stays shown and enabled with the kill switch on. */}
      {/* 261216-web-canvas-fidelity U4 (BR4.12; NFR3.5): the warning notice of the canvas, the icon (aria-hidden) next
          to the text; the "⛔" written in text became the icon OctagonX. The role and the data-testid stay. */}
      {termsPending && (
        <CanvasNotice
          variant="warning"
          icon={TriangleAlert}
          role="status"
          data-testid="real-terms-pending"
        >
          <p>{copy.termsPending}</p>
        </CanvasNotice>
      )}
      <WithdrawPauseNotice reason={wallet.pausedReason} />
      {/* 261210-restyle-v2 U3 (W18 WebRealSaque; BR2.1, BR4.1): the cards Depositar and Sacar side by side when they
          fit, one below the other at 360 px; only their look changed, never when the withdrawal shows or is enabled.
          261213-canvas-fidelity U4 (BR3.1 to BR3.4): the cards of the artboard (base of 340 px, padding of 28 px, h2 of
          22 px); the sentence of the deposit (Q11), the destination with the short address in JetBrains Mono, and the
          note "O saque … fica disponível a qualquer momento" (Q12) OUTSIDE any branch of the three buttons.
          261216-web-canvas-fidelity U4 (BR4.1, BR4.2, BR4.7; D4-6, D4-7, D4-14): only classes and components of
          presentation changed: the large cards of the canvas, the whole address of the deposit on a block of radius 12
          with "Copiar" secondary, the blocks of the withdrawal in two columns only when the card is wide enough, the field
          in the width of the card, "Sacar" the PRIMARY pill (the color of the board, never the variant money) and "Sacar
          tudo" and "Vender tudo e sacar" secondary. No `disabled`, no condition, the same reads, body and destination. */}
      <div className="grid grid-cols-[repeat(auto-fit,minmax(min(100%,21.25rem),1fr))] items-start gap-5">
        <CardSection
          aria-labelledby="real-deposit-heading"
          className={cn(realPanelClasses, 'gap-3.5')}
          data-testid="real-deposit"
        >
          <h2 id="real-deposit-heading" className={cardTitleClasses}>
            {copy.depositTitle}
          </h2>
          <p className="my-0 text-text-secondary">{copy.depositIntro}</p>
          <p className={cn(actionsClasses, 'my-0 gap-2.5')}>
            <span
              className={cn(
                realValueClasses,
                'min-w-0 flex-[1_1_12.5rem] rounded-md bg-muted px-3.5 py-3 text-sm break-all',
              )}
              data-testid="real-deposit-address"
            >
              {wallet.address}
            </span>{' '}
            <button
              type="button"
              className={canvasButtonVariants({ variant: 'secondary' })}
              onClick={() => void copyAddress()}
              data-testid="real-deposit-copy"
            >
              {text.copy}
            </button>
          </p>
          {copied && (
            <p role="status" className="my-0">
              {copied}
            </p>
          )}
          <p className={cardNoteClasses}>{copy.depositNote}</p>
        </CardSection>
        {/* 261229-cadastro-usuario U5: the card taken out to a file of its own, for the screen of who can only leave. */}
        <WithdrawCard
          wallet={wallet}
          api={api}
          reads={reads}
          reloadWallet={reloadWallet}
          readRemaining={readRemaining}
          newKey={newKey}
        />
      </div>
    </>
  );
}
