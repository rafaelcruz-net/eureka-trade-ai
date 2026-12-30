'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  denseTableClasses,
  mutedText,
  noticeClasses,
  pageClasses,
  screenHeaderClasses,
} from '@/components/screen-classes';
import { TableScroll } from '@/components/TableScroll';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Table } from '@/components/ui/table';
import { inviteVariant } from '@/lib/status-variants';
import { useApi } from '@/lib/api/ApiProvider';
import type { Invite } from '@/lib/api/admin-api';
import { browserTimeZone, dateTime, visibleText } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { cn } from '@/lib/utils';
import { useFailure } from '@/features/auth/use-failure';
import { IssueInviteDialog } from '@/features/invites/IssueInviteDialog';
import { RevokeInviteDialog } from '@/features/invites/RevokeInviteDialog';

const text = messages.invites;

/** With the registration on, nobody can enter with an open invitation without an e-mail (BR5.3). */
function lacksEmail(invite: Invite): boolean {
  return invite.status === 'PENDING' && invite.email === null;
}

/** 261229-cadastro-usuario U2 (BR5.3; board 17): for whom the invitation is, as text, or why there is no e-mail. */
function EmailCell({ invite }: { invite: Invite }) {
  if (invite.status === 'PENDING' && invite.email !== null) {
    return (
      <td className="min-w-48 [overflow-wrap:anywhere]" data-testid="invite-email">
        {visibleText(invite.email)}
      </td>
    );
  }
  const erased = invite.status === 'USED' ? text.emailErasedAfterUse : text.emailErased;
  return (
    <td className="min-w-48 text-muted-foreground" data-testid="invite-email">
      {lacksEmail(invite) ? text.withoutEmail : erased}
    </td>
  );
}

/**
 * A2, the invitations (F6; BR5.1 to BR5.3; AC7.1.1 to AC7.1.4): the list newest first with the state in TEXT, the
 * validity and the suffix of the code, by cursor; "+ Emitir convite" and "Revogar" behind their dialogs.
 */
export function InvitesPage({
  guestAppOrigin = 'http://localhost:3000',
  timeZone = browserTimeZone(),
  now,
}: {
  guestAppOrigin?: string;
  timeZone?: string;
  now?: () => number;
}) {
  const api = useApi();
  const handled = useFailure();
  const [items, setItems] = useState<Invite[] | null>(null);
  // 261229-cadastro-usuario U2 (BR5.1, BR5.3): what the last reading said; false until one succeeds.
  const [registrationRequired, setRegistrationRequired] = useState(false);
  const [next, setNext] = useState<string | null>(null);
  const [failed, setFailed] = useState(false);
  const [issuing, setIssuing] = useState(false);
  const [revoking, setRevoking] = useState<Invite | null>(null);
  const opener = useRef<HTMLElement | null>(null);

  const load = useCallback(
    async (cursor: string | null) => {
      setFailed(false);
      try {
        const page = await api.listInvites(cursor);
        setItems((current) => (cursor && current ? [...current, ...page.items] : page.items));
        setNext(page.nextCursor ?? null);
        setRegistrationRequired(page.registrationRequired);
      } catch (failure) {
        if (!handled(failure)) {
          setFailed(true);
        }
      }
    },
    [api, handled],
  );

  useEffect(() => {
    void load(null);
  }, [load]);

  function replaceRow(invite: Invite) {
    setItems((current) =>
      (current ?? []).map((row) => (row.inviteId === invite.inviteId ? invite : row)),
    );
  }

  return (
    <section aria-labelledby="invites-title" className={pageClasses} data-testid="invites-page">
      {/* 261213-canvas-fidelity U5 (BR4.1; artboard AdminConvites): the list in its own named section, "+ Emitir
          convite" at the top on the right and the table region named "Tabela de convites". */}
      <section aria-label={text.listLabel} className={pageClasses}>
        <div className={cn(screenHeaderClasses, 'justify-end')}>
          <Button
            type="button"
            data-testid="invites-issue"
            onClick={(event) => {
              opener.current = event.currentTarget;
              setIssuing(true);
            }}
          >
            {text.issue}
          </Button>
        </div>
        {failed ? (
          <p role="alert" className={noticeClasses('destructive')} data-testid="invites-error">
            {text.error}
          </p>
        ) : null}
        {items === null && !failed ? (
          <LoadingState testId="invites-loading">{text.loading}</LoadingState>
        ) : null}
        {items !== null && items.length === 0 ? (
          <p className={mutedText} data-testid="invites-empty">
            {text.empty}
          </p>
        ) : null}
        {items !== null && items.length > 0 ? (
          // 261206-frontend-redesign U4 (BR4.10): a dense table in its own scroll region, with a fixed header.
          <TableScroll label={text.tableLabel} testId="invites-scroll">
            <Table className={denseTableClasses} data-testid="invites-table">
              <thead>
                <tr>
                  <th scope="col">{text.columns.status}</th>
                  {registrationRequired ? <th scope="col">{text.columns.email}</th> : null}
                  <th scope="col">{text.columns.suffix}</th>
                  <th scope="col">{text.columns.expires}</th>
                  <th scope="col">{text.columns.created}</th>
                  <th scope="col">{text.columns.actions}</th>
                </tr>
              </thead>
              <tbody>
                {items.map((invite) => (
                  <tr key={invite.inviteId} data-testid={`invite-row-${invite.inviteId}`}>
                    <td data-testid="invite-status">
                      {/* 261210-restyle-v2 U4 (BR3.1): the state in its badge, the text of today. */}
                      <Badge variant={inviteVariant(invite.status)}>
                        {registrationRequired && lacksEmail(invite)
                          ? text.noLongerValid
                          : (text.status[invite.status] ?? invite.status)}
                      </Badge>
                    </td>
                    {registrationRequired ? <EmailCell invite={invite} /> : null}
                    <td className="font-mono">…{invite.codeSuffix}</td>
                    <td className="whitespace-nowrap">{dateTime(invite.expiresAt, timeZone)}</td>
                    <td className="whitespace-nowrap">{dateTime(invite.createdAt, timeZone)}</td>
                    <td>
                      {invite.status === 'PENDING' ? (
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          data-testid={`invite-revoke-${invite.inviteId}`}
                          onClick={(event) => {
                            opener.current = event.currentTarget;
                            setRevoking(invite);
                          }}
                        >
                          {text.revoke}
                        </Button>
                      ) : null}
                    </td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </TableScroll>
        ) : null}
        {next ? (
          <Button
            type="button"
            variant="outline"
            className="w-fit"
            data-testid="invites-more"
            onClick={() => void load(next)}
          >
            {text.more}
          </Button>
        ) : null}
      </section>
      {issuing ? (
        <IssueInviteDialog
          guestAppOrigin={guestAppOrigin}
          timeZone={timeZone}
          registrationRequired={registrationRequired}
          now={now}
          returnFocusTo={opener.current}
          onFailure={handled}
          onClose={() => setIssuing(false)}
          onStale={() => void load(null)}
          onIssued={(invite) => {
            // The list never keeps the code: only the row without it (BR5.1).
            const { code: _code, ...row } = invite;
            void _code;
            // A repeated call can answer with an invitation that a new reading already brought.
            setItems((current) => [
              row,
              ...(current ?? []).filter((other) => other.inviteId !== row.inviteId),
            ]);
          }}
        />
      ) : null}
      {revoking ? (
        <RevokeInviteDialog
          invite={revoking}
          returnFocusTo={opener.current}
          onFailure={handled}
          onClose={() => setRevoking(null)}
          onRefresh={() => void load(null)}
          onRevoked={(invite) => {
            replaceRow(invite);
            setRevoking(null);
          }}
        />
      ) : null}
    </section>
  );
}
