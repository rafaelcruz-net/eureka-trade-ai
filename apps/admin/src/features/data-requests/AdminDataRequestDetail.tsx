'use client';

import { Check } from 'lucide-react';
import Link from 'next/link';
import { useCallback, useEffect, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  actionsClasses,
  definitionListClasses,
  fieldClasses,
  fieldErrorText,
  mutedText,
  noticeClasses,
  pageClasses,
  plainTextClasses,
  sectionTitleClasses,
  textareaClasses,
  textLinkClasses,
} from '@/components/screen-classes';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardSection } from '@/components/ui/card';
import { dataRequestVariant } from '@/lib/status-variants';
import { Label } from '@/components/ui/label';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { ApiError } from '@/lib/api/client';
import { cn } from '@/lib/utils';
import { useApi } from '@/lib/api/ApiProvider';
import type { AdminDataRequest, DataRequestTransition } from '@/lib/api/admin-api';
import { browserTimeZone, dateTime } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { useFailure } from '@/features/auth/use-failure';
import { AccessSummaryView } from '@/features/data-requests/AccessSummaryView';
import { DeadlineAlert } from '@/features/data-requests/DeadlineAlert';
import { ReplyToContact } from '@/features/data-requests/ReplyToContact';
import { VerificationPanel } from '@/features/data-requests/VerificationPanel';
import { reasonOf } from '@/features/data-requests/errors';
import { AnonymizeAccountButton } from '@/features/data-requests/AnonymizeAccountButton';
import { BackLink } from '@/features/data-requests/BackLink';
import { AccountState } from '@/features/accounts/AccountState';
import { AdminShell } from '@/features/layout/AdminShell';

const text = messages.dataRequests;

type Load =
  | { kind: 'loading' }
  | { kind: 'error'; notFound: boolean }
  | { kind: 'ready'; request: AdminDataRequest };

/** BR4.11: an EMAIL Access or Deletion linked to an account goes through the signature verification. */
export function needsVerification(request: AdminDataRequest): boolean {
  return (
    request.origin === 'EMAIL' &&
    (request.type === 'ACCESS' || request.type === 'DELETION') &&
    request.userId !== null
  );
}

/**
 * u4-data-requests (T6a; F2 steps 2 to 4; BR4.5, BR4.8, BR4.9, BR4.17; US5.3 to US5.6): one request with its text as
 * plain text, the editable response (prefilled with the model for a Correction), the reason of a refusal with the model
 * texts, the actions allowed in its situation, the preview of the Access summary with "Liberar resumo", the
 * verification and, for a closed EMAIL request, the reply to the contact. Every message is announced in an `aria-live`
 * region; a refused action keeps the typed texts.
 */
export function AdminDataRequestDetail({
  requestId,
  timeZone = browserTimeZone(),
  now = () => Date.now(),
  newKey = () => crypto.randomUUID(),
}: {
  requestId: string;
  timeZone?: string;
  now?: () => number;
  newKey?: () => string;
}) {
  const api = useApi();
  const handled = useFailure();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const [response, setResponse] = useState('');
  const [reason, setReason] = useState('');
  const [release, setRelease] = useState(false);
  const [busy, setBusy] = useState(false);
  const [note, setNote] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const show = useCallback((request: AdminDataRequest) => {
    setLoad({ kind: 'ready', request });
    setResponse((current) =>
      current.length > 0
        ? current
        : (request.response ?? (request.type === 'CORRECTION' ? text.templateText.CORRECTION : '')),
    );
  }, []);

  const fetchRequest = useCallback(async () => {
    setLoad({ kind: 'loading' });
    try {
      show(await api.getDataRequest(requestId));
    } catch (failure) {
      if (!handled(failure)) {
        setLoad({
          kind: 'error',
          notFound: failure instanceof ApiError && failure.status === 404,
        });
      }
    }
  }, [api, handled, requestId, show]);

  useEffect(() => {
    void fetchRequest();
  }, [fetchRequest]);

  async function transition(to: DataRequestTransition['to']) {
    setBusy(true);
    setError(null);
    setNote(null);
    try {
      const changed = await api.transitionDataRequest(
        requestId,
        {
          to,
          response: to === 'DONE' && response.trim().length > 0 ? response : null,
          refusalReason: to === 'REFUSED' ? reason : null,
          releaseAccessSummary: to === 'DONE' && release,
        },
        newKey(),
      );
      show(changed);
      setNote(text.transitioned(text.status[changed.status] ?? changed.status));
    } catch (failure) {
      if (!handled(failure)) {
        setError(reasonOf(failure));
      }
    } finally {
      setBusy(false);
    }
  }

  // 261213-canvas-fidelity U1 (BR2.2, BR2.10, BR2.11): the detail mounts its own frame, which draws the single h1
  // (data-request-title) in every state: the title of the list while the request loads or fails, the title of the
  // request once ready, when the h1 also takes the focus (the key changes with the loaded request).
  const title =
    load.kind === 'ready'
      ? text.detailTitle(text.types[load.request.type] ?? load.request.type)
      : text.title;
  return (
    <AdminShell
      title={title}
      titleId="data-request-title"
      focusTitleKey={load.kind === 'ready' ? `ready-${load.request.requestId}` : undefined}
    >
      {body()}
    </AdminShell>
  );

  function body() {
    if (load.kind === 'loading') {
      return <LoadingState testId="data-request-loading">{text.detailLoading}</LoadingState>;
    }
    if (load.kind === 'error') {
      return (
        <div role="alert" className={noticeClasses('destructive')} data-testid="data-request-error">
          <p>{load.notFound ? text.notFound : text.detailError}</p>
          <Button
            type="button"
            variant="outline"
            size="sm"
            data-testid="data-request-retry"
            onClick={() => void fetchRequest()}
          >
            {text.retry}
          </Button>
          <p>
            <Link href="/pedidos" className={textLinkClasses}>
              {text.back}
            </Link>
          </p>
        </div>
      );
    }

    const request = load.request;
    const open =
      request.status === 'RECEIVED' ||
      request.status === 'AWAITING_VERIFICATION' ||
      request.status === 'IN_PROGRESS';
    const canStart = request.status === 'RECEIVED' && !needsVerification(request);
    const canFinish = request.status === 'IN_PROGRESS';
    const canRefuse =
      request.status === 'IN_PROGRESS' || request.status === 'AWAITING_VERIFICATION';

    return (
      <section
        aria-labelledby="data-request-title"
        className={pageClasses}
        data-testid="data-request-detail"
      >
        <BackLink label={text.back} testId="data-request-back" />
        {/* 261213-canvas-fidelity U5 (BR9.3; artboard AdminPedido): the section "Dados do pedido" with the badges on
            top (the situation and the due date in data-request-status, the verified identity with its check icon),
            the list Conta ligada, Recebido em and Prazo, and "Texto do pedido" as plain text. */}
        <CardSection aria-label={text.detailLabel}>
          <div className="flex flex-wrap items-center gap-2">
            <span data-testid="data-request-status" className="flex flex-wrap items-center gap-2">
              {/* 261210-restyle-v2 U4 (BR3.2): the state and the due date in their badges, the text of today. */}
              <Badge variant={dataRequestVariant(request.status)}>
                {text.status[request.status] ?? request.status}
              </Badge>{' '}
              <DeadlineAlert request={request} now={now()} />
            </span>
            {request.identityVerified ? (
              <Badge variant="success" data-testid="data-request-verified">
                <Check aria-hidden="true" className="size-3.5" />
                {text.identityVerified}
              </Badge>
            ) : null}
          </div>
          <dl className={definitionListClasses}>
            <dt>{text.account}</dt>
            <dd data-testid="data-request-account">
              <AccountState userId={request.userId} anonymized={request.accountAnonymized} />
            </dd>
            <dt>{text.columns.receivedAt}</dt>
            <dd>{dateTime(request.receivedAt, timeZone)}</dd>
            <dt>{text.columns.dueAt}</dt>
            <dd>{dateTime(request.dueAt, timeZone)}</dd>
          </dl>
          <h2 id="data-request-details-title" className={sectionTitleClasses}>
            {text.details}
          </h2>
          <p className={cn(plainTextClasses, 'text-sm')} data-testid="data-request-details">
            {request.details}
          </p>
        </CardSection>
        {/* 261213-canvas-fidelity U5 (BR9.4; deviation nº 41): the LGPD controls the artboard does not draw stay after
            its elements, with the data-testid, texts and conditions of today: first Origem and Contato. */}
        <Card>
          <dl className={definitionListClasses}>
            <dt>{text.columns.origin}</dt>
            <dd>{text.origins[request.origin] ?? request.origin}</dd>
            {request.contact ? (
              <>
                <dt>{text.contact}</dt>
                <dd data-testid="data-request-contact">{request.contact}</dd>
              </>
            ) : null}
          </dl>
        </Card>
        {needsVerification(request) ? (
          <VerificationPanel
            request={request}
            timeZone={timeZone}
            onChanged={show}
            newKey={newKey}
          />
        ) : null}
        {request.accessSummaryPreview ? (
          <AccessSummaryView
            summary={request.accessSummaryPreview}
            title={text.preview}
            timeZone={timeZone}
            testId="data-request-preview"
          />
        ) : null}
        {request.accessSummary ? (
          <AccessSummaryView
            summary={request.accessSummary}
            title={text.released}
            timeZone={timeZone}
            testId="data-request-released"
          />
        ) : null}
        {/* 261213-canvas-fidelity U5: "Resposta", "Concluir" and "Recusar" stay in the card of the actions, in the order
            of today (templates, response, reason, release, anonymize, start, done, refuse), because the reading order
            of the keyboard is a case kept without change; moving them into "Dados do pedido" goes to the founder. */}
        {open ? (
          <Card className="gap-4" data-testid="data-request-actions">
            <h2 className={sectionTitleClasses}>{text.templates}</h2>
            <div className={actionsClasses}>
              <Button
                type="button"
                variant="outline"
                size="sm"
                data-testid="data-request-template-correction"
                onClick={() => setResponse(text.templateText.CORRECTION)}
              >
                {text.templateCorrection}
              </Button>{' '}
              <Button
                type="button"
                variant="outline"
                size="sm"
                data-testid="data-request-template-identity"
                onClick={() => setReason(text.templateText.IDENTITY)}
              >
                {text.templateIdentity}
              </Button>{' '}
              <Button
                type="button"
                variant="outline"
                size="sm"
                data-testid="data-request-template-wallet"
                onClick={() => setReason(text.templateText.WALLET)}
              >
                {text.templateWallet}
              </Button>
            </div>
            <div className={fieldClasses}>
              <Label htmlFor="data-request-response">{text.response}</Label>
              <p id="data-request-response-help" className={mutedText}>
                {text.responseHelp}
              </p>
              <textarea
                id="data-request-response"
                rows={6}
                className={textareaClasses}
                value={response}
                aria-describedby="data-request-response-help"
                data-testid="data-request-response"
                onChange={(event) => setResponse(event.target.value)}
              />
            </div>
            <div className={fieldClasses}>
              <Label htmlFor="data-request-reason">{text.refusalReason}</Label>
              <p id="data-request-reason-help" className={mutedText}>
                {text.refusalHelp}
              </p>
              <textarea
                id="data-request-reason"
                rows={3}
                className={textareaClasses}
                value={reason}
                aria-describedby="data-request-reason-help"
                data-testid="data-request-reason"
                onChange={(event) => setReason(event.target.value)}
              />
            </div>
            {request.type === 'ACCESS' && canFinish ? (
              <p className="my-0 flex items-center gap-2 text-sm">
                {/* BR4.14: the native checkbox the tests drive. */}
                <input
                  id="data-request-release"
                  type="checkbox"
                  className={nativeControlClasses.checkbox}
                  checked={release}
                  data-testid="data-request-release"
                  onChange={(event) => setRelease(event.target.checked)}
                />{' '}
                <label htmlFor="data-request-release">{text.releaseSummary}</label>
              </p>
            ) : null}
            <div className={actionsClasses}>
              <AnonymizeAccountButton
                request={request}
                newKey={newKey}
                onAnonymized={(result) => {
                  setError(null);
                  setNote(
                    result.alreadyAnonymized ? text.anonymization.already : text.anonymization.done,
                  );
                  void fetchRequest();
                }}
              />
              {canStart ? (
                <Button
                  type="button"
                  disabled={busy}
                  data-testid="data-request-start"
                  onClick={() => void transition('IN_PROGRESS')}
                >
                  {busy ? text.saving : text.start}
                </Button>
              ) : null}
              {canFinish ? (
                <Button
                  type="button"
                  disabled={busy}
                  data-testid="data-request-done"
                  onClick={() => void transition('DONE')}
                >
                  {busy ? text.saving : text.done}
                </Button>
              ) : null}
              {canRefuse ? (
                <Button
                  type="button"
                  variant="outline"
                  disabled={busy}
                  data-testid="data-request-refuse"
                  onClick={() => void transition('REFUSED')}
                >
                  {text.refuse}
                </Button>
              ) : null}
            </div>
          </Card>
        ) : (
          <>
            {request.response ? (
              <Card className="gap-2">
                <h2 className={sectionTitleClasses}>{text.response}</h2>
                <p
                  className={cn(plainTextClasses, 'text-sm')}
                  data-testid="data-request-final-response"
                >
                  {request.response}
                </p>
              </Card>
            ) : null}
            {request.refusalReason ? (
              <Card className="gap-2">
                <h2 className={sectionTitleClasses}>{text.refusalReason}</h2>
                <p
                  className={cn(plainTextClasses, 'text-sm')}
                  data-testid="data-request-final-reason"
                >
                  {request.refusalReason}
                </p>
              </Card>
            ) : null}
          </>
        )}
        {request.origin === 'EMAIL' && !open ? (
          <ReplyToContact request={request} timeZone={timeZone} onChanged={show} newKey={newKey} />
        ) : null}
        <div aria-live="polite" data-testid="data-request-messages">
          {note ? (
            <p className={noticeClasses()} data-testid="data-request-note">
              {note}
            </p>
          ) : null}
          {error ? (
            <p className={fieldErrorText} data-testid="data-request-action-error">
              {error}
            </p>
          ) : null}
        </div>
      </section>
    );
  }
}
