'use client';

import { useCallback, useEffect, useState } from 'react';
import { ApiError } from '@/lib/api/client';
import { useApi } from '@/lib/api/ApiProvider';
import type { DataRequestView } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { noticeClasses } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { CanvasCard, canvasCardTitleClasses } from '@/components/ui/canvas/card';
import { DataRequestDetail } from '@/features/data-requests/DataRequestDetail';
import { DataRequestForm } from '@/features/data-requests/DataRequestForm';
import { DataRequestList } from '@/features/data-requests/DataRequestList';

const text = messages.dataRequests;

type Load =
  | { kind: 'loading' }
  | { kind: 'error' }
  | { kind: 'ready'; requests: DataRequestView[] };

/**
 * u4-data-requests (T5; F1; US5.1, US5.2; NFR4.1, NFR4.2): the section "Meus dados (LGPD)" of the Account - the form,
 * the list of the person's requests (loading, error with "Tentar de novo", and empty states, each in text) and the
 * detail of the selected one. A 401 ends the session like the rest of the Account.
 */
export function DataRequestsSection({
  timeZone,
  onSessionEnded,
  newKey,
  corrections,
}: {
  timeZone?: string;
  onSessionEnded: () => void;
  newKey?: () => string;
  /** 261229-cadastro-usuario U6: each increase opens the form with the type "correction". */
  corrections?: number;
}) {
  const api = useApi();
  const [load, setLoad] = useState<Load>({ kind: 'loading' });
  const [selectedId, setSelectedId] = useState<string | null>(null);

  const fetchRequests = useCallback(async () => {
    setLoad({ kind: 'loading' });
    try {
      setLoad({ kind: 'ready', requests: await api.listDataRequests() });
    } catch (failure) {
      if (failure instanceof ApiError && failure.status === 401) {
        onSessionEnded();
        return;
      }
      setLoad({ kind: 'error' });
    }
  }, [api, onSessionEnded]);

  useEffect(() => {
    void fetchRequests();
  }, [fetchRequests]);

  function created(request: DataRequestView) {
    setLoad((current) =>
      current.kind === 'ready'
        ? { kind: 'ready', requests: [request, ...current.requests] }
        : { kind: 'ready', requests: [request] },
    );
  }

  const selected =
    load.kind === 'ready'
      ? (load.requests.find((request) => request.requestId === selectedId) ?? null)
      : null;

  return (
    // 261216-web-canvas-fidelity U3 (BR3.16, BR3.20; Q9; WebConta): the card "Pedidos sobre os seus dados (LGPD)" of the
    // canvas, its form and list inside it; the introduction is gone (Q9) and the title of the list stays for screen
    // readers only.
    <CanvasCard
      as="section"
      aria-labelledby="data-requests-title"
      data-testid="data-requests-section"
    >
      <h2 id="data-requests-title" className={canvasCardTitleClasses}>
        {text.title}
      </h2>
      <DataRequestForm
        timeZone={timeZone}
        onCreated={created}
        onSessionEnded={onSessionEnded}
        newKey={newKey}
        corrections={corrections}
      />
      <h3 className="sr-only">{text.listTitle}</h3>
      {load.kind === 'loading' && (
        <p role="status" className="my-0 text-sm" data-testid="data-requests-loading">
          {text.loading}
        </p>
      )}
      {load.kind === 'error' && (
        <div
          role="alert"
          className={noticeClasses('destructive')}
          data-testid="data-requests-error"
        >
          <p>
            <strong>{text.errorTitle}</strong>
          </p>
          <p>{text.errorBody}</p>
          <button
            type="button"
            className={buttonVariants({ variant: 'outline' })}
            data-testid="data-requests-retry"
            onClick={() => void fetchRequests()}
          >
            {text.retry}
          </button>
        </div>
      )}
      {load.kind === 'ready' && (
        <DataRequestList
          requests={load.requests}
          selectedId={selectedId}
          timeZone={timeZone}
          onOpen={(requestId) =>
            setSelectedId((current) => (current === requestId ? null : requestId))
          }
        />
      )}
      {selected && (
        <DataRequestDetail
          request={selected}
          timeZone={timeZone}
          onClose={() => setSelectedId(null)}
        />
      )}
    </CanvasCard>
  );
}
