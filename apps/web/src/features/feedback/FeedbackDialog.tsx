'use client';

import { useEffect, useRef, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { FeedbackScreen } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { MAX_FEEDBACK, codePoints } from '@/features/feedback/screens';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogFooter, DialogTitle } from '@/components/ui/dialog';
import { fieldClasses } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { cn } from '@/lib/utils';

const COUNTER = new Intl.NumberFormat('pt-BR');

/**
 * S9 (BR6.1, BR6.3, BR7.3; NFR10.5): the comment dialog. It never leaves the screen: the screen of origin comes from the
 * route, the counter shows the characters used of 2.000, and the text stays in the field until a 201 arrives (400, 429,
 * 503 or no network show the reason and keep it). The Idempotency-Key is generated when the dialog opens and reused on
 * every new attempt, so a retry never creates a second comment. The focus stays inside the dialog (Tab cycles, Esc
 * closes) and returns to the item that opened it.
 */
export function FeedbackDialog({
  screen,
  onClose,
  onSent,
  newKey = () => crypto.randomUUID(),
}: {
  screen: FeedbackScreen;
  onClose: () => void;
  onSent: () => void;
  newKey?: () => string;
}) {
  const api = useApi();
  const [key] = useState(newKey);
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const field = useRef<HTMLTextAreaElement>(null);

  useEffect(() => {
    field.current?.focus();
  }, []);

  const used = codePoints(text);
  const tooLong = used > MAX_FEEDBACK;
  const blank = text.trim().length === 0;

  async function send() {
    if (blank) {
      setError(messages.feedback.empty);
      return;
    }
    if (tooLong) {
      setError(messages.feedback.tooLong);
      return;
    }
    setSending(true);
    setError(null);
    try {
      await api.sendFeedback({ screen, text }, key);
      onSent();
    } catch (failure) {
      setError(reasonOf(failure));
      setSending(false);
    }
  }

  // 261206-frontend-redesign U1 (C3, BR1.19, BR1.21): the Radix Dialog of the UI kit, whose scroll lock carries the nonce
  // of the request (the CSP spec opens this dialog to prove it). Same title, role, testids, texts and focus rules; as
  // before, a click outside does not close it.
  return (
    <Dialog
      open
      onOpenChange={(open) => {
        if (!open) {
          onClose();
        }
      }}
    >
      <DialogContent
        aria-modal="true"
        aria-describedby="feedback-dialog-visibility"
        data-testid="feedback-dialog"
        onOpenAutoFocus={(event) => {
          event.preventDefault();
          field.current?.focus();
        }}
        onPointerDownOutside={(event) => event.preventDefault()}
        onInteractOutside={(event) => event.preventDefault()}
      >
        <DialogTitle>{messages.feedback.title}</DialogTitle>
        <p className="text-sm" data-testid="feedback-dialog-screen">
          {messages.feedback.screen(screen)}
        </p>
        <p
          id="feedback-dialog-visibility"
          className="text-sm text-muted-foreground"
          data-testid="feedback-dialog-visibility"
        >
          {messages.feedback.visibility}
        </p>
        <div className="grid gap-2">
          <Label htmlFor="feedback-dialog-text">{messages.feedback.label}</Label>
          <p id="feedback-dialog-help" className="text-sm text-muted-foreground">
            {messages.feedback.help}
          </p>
          <textarea
            id="feedback-dialog-text"
            ref={field}
            rows={6}
            value={text}
            className={cn(fieldClasses, 'h-auto min-h-32 py-2')}
            aria-describedby="feedback-dialog-help feedback-dialog-counter"
            aria-invalid={tooLong || undefined}
            data-testid="feedback-dialog-text"
            onChange={(event) => setText(event.target.value)}
          />
          <p
            id="feedback-dialog-counter"
            data-testid="feedback-dialog-counter"
            className={cn(
              'text-xs tabular-nums',
              tooLong ? 'field-error text-destructive' : 'text-muted-foreground',
            )}
          >
            {messages.feedback.counter(COUNTER.format(used))}
          </p>
        </div>
        {error ? (
          <p
            role="alert"
            className="field-error text-sm text-destructive"
            data-testid="feedback-dialog-error"
          >
            {error}
          </p>
        ) : null}
        <DialogFooter className="dialog-actions">
          <Button
            type="button"
            data-testid="feedback-dialog-send"
            disabled={sending}
            onClick={() => void send()}
          >
            {sending ? messages.feedback.sending : messages.feedback.send}
          </Button>
          <Button
            type="button"
            variant="outline"
            data-testid="feedback-dialog-cancel"
            onClick={onClose}
          >
            {messages.feedback.cancel}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

/** The reason in pt-BR for each failure of C6; the text always stays in the field. */
export function reasonOf(failure: unknown): string {
  if (!(failure instanceof ApiError)) {
    return messages.feedback.unavailable;
  }
  if (failure.status === 0) {
    return messages.feedback.network;
  }
  if (failure.status === 429) {
    const minutes = Math.max(1, Math.ceil((failure.retryAfterSeconds ?? 60) / 60));
    return messages.feedback.rateLimited(minutes);
  }
  if (failure.status === 400) {
    const tooLong = failure.fields.some(
      (field) => field.field === 'text' && /2000/.test(field.message),
    );
    return tooLong ? messages.feedback.tooLong : messages.feedback.invalid;
  }
  if (failure.status === 401) {
    return messages.feedback.sessionEnded;
  }
  return messages.feedback.unavailable;
}
