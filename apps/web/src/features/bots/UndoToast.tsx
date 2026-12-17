'use client';

import { useEffect, useRef, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { canvasButtonVariants } from '@/components/ui/canvas/button';
import { canvasNoticeClasses } from '@/components/ui/canvas/notice';
import { cn } from '@/lib/utils';
import { deletionMessages as text } from '@/features/bots/deletion-messages';

/** BR7.2: the notice stays 10 s (the server keeps 5 s more of slack for the latency). */
export const UNDO_VISIBLE_MS = 10_000;

type Phase = { kind: 'open' } | { kind: 'undoing' } | { kind: 'done'; message: string };

/**
 * 261201-bot-delete-discovery U2, M7 (BR7.2; interaction-spec.md C7): the notice "Desfazer" of the last deletion,
 * only on the list of the bots. It says the name of the bot in a `role="status"` region, takes the focus on "Desfazer",
 * stays {@link UNDO_VISIBLE_MS} and pauses its count while the focus or the mouse is on it. A new deletion replaces it
 * (the list gives it a new `key`); leaving the list unmounts it and the bot stays deleted. An undo that arrives late is
 * "Não foi possível desfazer: o tempo acabou."
 */
export function UndoToast({
  name,
  onUndo,
  onDismiss,
  visibleMs = UNDO_VISIBLE_MS,
}: {
  name: string;
  onUndo: () => Promise<void>;
  onDismiss: () => void;
  visibleMs?: number;
}) {
  const [phase, setPhase] = useState<Phase>({ kind: 'open' });
  const [paused, setPaused] = useState(false);
  const remaining = useRef(visibleMs);
  const startedAt = useRef(Date.now());
  const button = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    button.current?.focus();
  }, []);

  useEffect(() => {
    if (phase.kind !== 'open' || paused) {
      return undefined;
    }
    startedAt.current = Date.now();
    const timer = setTimeout(onDismiss, remaining.current);
    return () => {
      clearTimeout(timer);
      remaining.current = Math.max(0, remaining.current - (Date.now() - startedAt.current));
    };
  }, [phase.kind, paused, onDismiss]);

  async function undo() {
    setPhase({ kind: 'undoing' });
    try {
      await onUndo();
      setPhase({ kind: 'done', message: text.undo.restored(name) });
    } catch (failure) {
      setPhase({
        kind: 'done',
        message:
          failure instanceof ApiError && failure.code === 'UNDO_WINDOW_EXPIRED'
            ? text.undo.expired
            : text.undo.failed,
      });
    }
  }

  return (
    <div
      role="status"
      aria-live="polite"
      // 261216-web-canvas-fidelity U3 (BR3.10; Q1): the notice of the canvas (CanvasNotice), in the flow of the list,
      // with the same behaviour, texts and data-testid; no shadow (the canvas puts one only on dialogs).
      className={cn(canvasNoticeClasses, 'flex-wrap items-center')}
      data-testid="bots-undo-toast"
      data-paused={paused ? 'true' : 'false'}
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
      onFocus={() => setPaused(true)}
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget as Node | null)) {
          setPaused(false);
        }
      }}
    >
      {phase.kind === 'done' ? (
        <>
          <p data-testid="bots-undo-message">{phase.message}</p>
          <button
            type="button"
            className={canvasButtonVariants({ variant: 'secondary', size: 'sm' })}
            data-testid="bots-undo-close"
            onClick={onDismiss}
          >
            {text.undo.close}
          </button>
        </>
      ) : (
        <>
          <p data-testid="bots-undo-message">{text.undo.deleted(name)}</p>
          <button
            ref={button}
            type="button"
            className={canvasButtonVariants({ variant: 'primary', size: 'sm' })}
            data-testid="bots-undo"
            disabled={phase.kind === 'undoing'}
            onClick={() => void undo()}
          >
            {phase.kind === 'undoing' ? text.undo.undoing : text.undo.action}
          </button>
        </>
      )}
    </div>
  );
}
