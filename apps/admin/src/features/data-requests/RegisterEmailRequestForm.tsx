'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import {
  fieldClasses,
  fieldErrorText,
  formClasses,
  mutedText,
  pageClasses,
  textareaClasses,
} from '@/components/screen-classes';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { ApiError } from '@/lib/api/client';
import { cn } from '@/lib/utils';
import { useApi } from '@/lib/api/ApiProvider';
import type { DataRequestType } from '@/lib/api/admin-api';
import { codePoints, count } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { useFailure } from '@/features/auth/use-failure';
import { reasonOf } from '@/features/data-requests/errors';
import { BackLink } from '@/features/data-requests/BackLink';

const text = messages.dataRequests;
const TYPES: DataRequestType[] = ['ACCESS', 'CORRECTION', 'DELETION', 'OTHER'];
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
const MAX_DETAILS = 1000;

type Field = 'type' | 'details' | 'contact' | 'receivedAt' | 'userId';

/** The instant of a `datetime-local` value, read in the time zone of the browser, as ISO-8601 UTC. */
export function toInstant(local: string): string | null {
  if (!local) {
    return null;
  }
  const parsed = new Date(local);
  return Number.isNaN(parsed.getTime()) ? null : parsed.toISOString();
}

/**
 * u4-data-requests (T6b; F3 step 1; BR4.10; US5.6): the registration of a request received by the e-mail of the DPO -
 * type, text (up to 1.000 characters), the contact, when it arrived and the optional account. Each field has a visible
 * label; the fields the server refuses are marked with their own message (never echoing the value). One
 * Idempotency-Key per form, reused on every attempt; a 201 opens the request.
 */
export function RegisterEmailRequestForm({
  newKey = () => crypto.randomUUID(),
}: {
  newKey?: () => string;
}) {
  const api = useApi();
  const router = useRouter();
  const handled = useFailure();
  const [key] = useState(newKey);
  const [type, setType] = useState<DataRequestType>('ACCESS');
  const [details, setDetails] = useState('');
  const [contact, setContact] = useState('');
  const [receivedAt, setReceivedAt] = useState('');
  const [userId, setUserId] = useState('');
  const [errors, setErrors] = useState<Partial<Record<Field, string>>>({});
  const [failure, setFailure] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  function check(): Partial<Record<Field, string>> {
    const found: Partial<Record<Field, string>> = {};
    if (details.trim().length === 0) {
      found.details = text.form.required;
    } else if (codePoints(details) > MAX_DETAILS) {
      found.details = text.form.tooLong;
    }
    if (!EMAIL.test(contact.trim())) {
      found.contact = text.form.invalidEmail;
    }
    if (toInstant(receivedAt) === null) {
      found.receivedAt = text.form.required;
    }
    return found;
  }

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const found = check();
    setErrors(found);
    setFailure(null);
    if (Object.keys(found).length > 0) {
      return;
    }
    setBusy(true);
    try {
      const registered = await api.registerEmailRequest(
        {
          type,
          details,
          contact: contact.trim(),
          receivedAt: toInstant(receivedAt) as string,
          userId: userId.trim().length > 0 ? userId.trim() : null,
        },
        key,
      );
      router.push(`/pedidos/${encodeURIComponent(registered.requestId)}`);
    } catch (refused) {
      if (handled(refused)) {
        return;
      }
      if (refused instanceof ApiError && refused.status === 400) {
        const marked: Partial<Record<Field, string>> = {};
        for (const field of refused.fields) {
          if (field.field in text.form.fieldErrors) {
            marked[field.field as Field] = text.form.fieldErrors[field.field];
          }
        }
        setErrors(marked);
      }
      setFailure(reasonOf(refused));
    } finally {
      setBusy(false);
    }
  }

  return (
    // 261206-frontend-redesign U4 (BR4.14; A8): the same form in a Card, every field with its visible Label; the type
    // stays the native <select> the tests drive.
    <form
      noValidate
      onSubmit={(event) => void submit(event)}
      className={pageClasses}
      data-testid="register-form"
    >
      {/* 261213-canvas-fidelity U5 (BR9.2; artboard AdminPedidoNovo; Q9 B): the link back to the list, the e-mail and
          the date side by side from 768 px, the identifier without its help text, up to 760 px. */}
      <BackLink label={text.back} testId="data-request-new-back" />
      <Card className={cn(formClasses, 'max-w-[47.5rem]')}>
        <div className={fieldClasses}>
          <Label htmlFor="register-type">{text.form.type}</Label>
          <select
            id="register-type"
            className={nativeControlClasses.select}
            value={type}
            data-testid="register-type"
            onChange={(event) => setType(event.target.value as DataRequestType)}
          >
            {TYPES.map((option) => (
              <option key={option} value={option}>
                {text.types[option]}
              </option>
            ))}
          </select>
          <FieldMessage field="type" errors={errors} />
        </div>
        <div className={fieldClasses}>
          <Label htmlFor="register-details">{text.form.details}</Label>
          <textarea
            id="register-details"
            rows={6}
            className={textareaClasses}
            value={details}
            aria-describedby="register-details-counter"
            aria-invalid={errors.details ? true : undefined}
            data-testid="register-details"
            onChange={(event) => setDetails(event.target.value)}
          />
          <p id="register-details-counter" className={mutedText} data-testid="register-counter">
            {text.form.counter(count(codePoints(details)))}
          </p>
          <FieldMessage field="details" errors={errors} />
        </div>
        <div className="grid min-w-0 gap-4 md:grid-cols-2">
          <div className={fieldClasses}>
            <Label htmlFor="register-contact">{text.form.contact}</Label>
            <Input
              id="register-contact"
              type="email"
              value={contact}
              aria-invalid={errors.contact ? true : undefined}
              data-testid="register-contact"
              onChange={(event) => setContact(event.target.value)}
            />
            <FieldMessage field="contact" errors={errors} />
          </div>
          <div className={fieldClasses}>
            <Label htmlFor="register-received-at">{text.form.receivedAt}</Label>
            <Input
              id="register-received-at"
              type="datetime-local"
              value={receivedAt}
              aria-invalid={errors.receivedAt ? true : undefined}
              data-testid="register-received-at"
              onChange={(event) => setReceivedAt(event.target.value)}
            />
            <FieldMessage field="receivedAt" errors={errors} />
          </div>
        </div>
        <div className={fieldClasses}>
          <Label htmlFor="register-user-id">{text.form.userId}</Label>
          <Input
            id="register-user-id"
            type="text"
            value={userId}
            aria-invalid={errors.userId ? true : undefined}
            data-testid="register-user-id"
            onChange={(event) => setUserId(event.target.value)}
          />
          <FieldMessage field="userId" errors={errors} />
        </div>
        <Button type="submit" className="w-fit" disabled={busy} data-testid="register-submit">
          {busy ? text.form.submitting : text.form.submit}
        </Button>
        <div aria-live="polite">
          {failure ? (
            <p className={fieldErrorText} data-testid="register-error">
              {failure}
            </p>
          ) : null}
        </div>
      </Card>
    </form>
  );
}

function FieldMessage({ field, errors }: { field: Field; errors: Partial<Record<Field, string>> }) {
  const message = errors[field];
  return message ? (
    <p className={fieldErrorText} data-testid={`register-${field}-error`}>
      {message}
    </p>
  ) : null;
}
