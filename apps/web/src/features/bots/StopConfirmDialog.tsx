'use client';

import { CanvasButton } from '@/components/ui/canvas/button';
import { CanvasDialogFooter } from '@/components/ui/canvas-dialog';
import { Dialog } from '@/features/bots/Dialog';
import { botMessages } from '@/features/bots/messages';
import { abbreviateMint } from '@/lib/format/format';

/** The confirmation of "Encerrar" with the open positions (AC4.3.4); Esc or "Cancelar" changes nothing. 261229-cadastro-usuario U5:
 * taken out of BotDetail for the screen of who can only leave. */
export function StopConfirmDialog({
  positions,
  loading = false,
  returnFocusTo,
  onCancel,
  onConfirm,
}: {
  /** The open positions; null when they could not be read. */
  positions: ReadonlyArray<{ mint: string }> | null;
  /** The positions are still being read: not a failure. */
  loading?: boolean;
  returnFocusTo: HTMLElement | null;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  const dialogText = botMessages.stopDialog;
  return (
    <Dialog
      title={dialogText.title}
      testId="bot-stop-dialog"
      onClose={onCancel}
      returnFocusTo={returnFocusTo}
    >
      <p className="my-0 text-text-secondary">{dialogText.intro}</p>
      {loading ? (
        <p role="status" className="my-0" data-testid="bot-stop-positions-loading">
          {dialogText.positionsLoading}
        </p>
      ) : positions === null ? (
        <p className="my-0" data-testid="bot-stop-positions-unread">
          {dialogText.positionsUnread}
        </p>
      ) : positions.length === 0 ? (
        <p className="my-0" data-testid="bot-stop-no-positions">
          {dialogText.noPositions}
        </p>
      ) : (
        <ul
          data-testid="bot-stop-positions"
          className="my-0 grid list-disc gap-1 pl-5 font-mono text-sm"
        >
          {positions.map((line) => (
            <li key={line.mint}>{abbreviateMint(line.mint)}</li>
          ))}
        </ul>
      )}
      <CanvasDialogFooter>
        <CanvasButton
          type="button"
          variant="secondary"
          data-testid="bot-stop-cancel"
          onClick={onCancel}
        >
          {dialogText.cancel}
        </CanvasButton>
        <CanvasButton
          type="button"
          variant="money"
          data-testid="bot-stop-confirm"
          onClick={onConfirm}
        >
          {dialogText.confirm}
        </CanvasButton>
      </CanvasDialogFooter>
    </Dialog>
  );
}
