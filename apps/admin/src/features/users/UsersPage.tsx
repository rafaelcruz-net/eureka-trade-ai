'use client';

import Link from 'next/link';
import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react';
import { LoadingState } from '@/components/LoadingState';
import {
  denseTableClasses,
  fieldClasses,
  fieldErrorText,
  mutedText,
  noticeClasses,
  pageClasses,
  sectionTitleClasses,
} from '@/components/screen-classes';
import { TableScroll } from '@/components/TableScroll';
import { Badge } from '@/components/ui/badge';
import { Button, buttonVariants } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { Table } from '@/components/ui/table';
import { useFailure } from '@/features/auth/use-failure';
import { AccountBlockDialog, type BlockAction } from '@/features/users/AccountBlockDialog';
import { CorrectRegistrationDialog } from '@/features/users/CorrectRegistrationDialog';
import { countryName } from '@/features/users/correction';
import { useApi } from '@/lib/api/ApiProvider';
import type { UserRow, UserState } from '@/lib/api/admin-api';
import { ApiError } from '@/lib/api/client';
import { browserTimeZone, codePoints, count, day, visibleText } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';
import { userVariant } from '@/lib/status-variants';
import { cn } from '@/lib/utils';

const text = messages.users;
const STATES: readonly UserState[] = [
  'ACTIVE',
  'REGISTRATION_PENDING',
  'REGISTRATION_REFUSED',
  'BLOCKED',
];
const MIN_TERM = 2;
const MAX_TERM = 254;
const PAGE_SIZE = 50;

/** What the list on the screen was asked with; the fields above it may already say something else. */
interface Search {
  state: UserState | '';
  term: string;
}

const EVERYBODY: Search = { state: '', term: '' };

/**
 * "Usuários" (261229-cadastro-usuario U6; US5.1 to US5.3; F3, F4; BR6.2, BR6.4; boards 14 and 15): the people with an
 * account, the newest first, with a filter and a search that run on the button or on Enter. The term goes in the body
 * of the request and lives only in this component. A new search goes back to the first page, and only the answer of the
 * last request counts. "Corrigir" exists only in a row with a registration; "Bloquear" or "Desbloquear" (U7,
 * boards 14 and 16), one of the two in every row.
 */
export function UsersPage({ timeZone = browserTimeZone() }: { timeZone?: string }) {
  const api = useApi();
  const handled = useFailure();
  // The handler changes with the session; the list is not read again for that.
  const handledRef = useRef(handled);
  useEffect(() => {
    handledRef.current = handled;
  }, [handled]);

  const [typed, setTyped] = useState<Search>(EVERYBODY);
  const [termError, setTermError] = useState<string | null>(null);
  const [shown, setShown] = useState<Search>(EVERYBODY);
  const [items, setItems] = useState<UserRow[] | null>(null);
  const [next, setNext] = useState<string | null>(null);
  /** The page that did not come: the first one, or the one after this cursor. */
  const [failed, setFailed] = useState<{ cursor: string | null } | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [correcting, setCorrecting] = useState<UserRow | null>(null);
  const [blocking, setBlocking] = useState<{ user: UserRow; action: BlockAction } | null>(null);

  const lastReading = useRef(0);
  const opener = useRef<HTMLElement | null>(null);
  const termField = useRef<HTMLInputElement>(null);
  const list = useRef<HTMLElement>(null);

  const read = useCallback(
    async (search: Search, cursor: string | null) => {
      const reading = ++lastReading.current;
      setFailed(null);
      if (cursor === null) {
        setShown(search);
        setItems(null);
        setNext(null);
      }
      try {
        const page = await api.searchUsers({
          limit: PAGE_SIZE,
          ...(search.state ? { state: search.state } : {}),
          ...(search.term ? { term: search.term } : {}),
          ...(cursor ? { cursor } : {}),
        });
        if (reading !== lastReading.current) {
          return;
        }
        setItems((before) => (cursor === null ? page.items : [...(before ?? []), ...page.items]));
        setNext(page.nextCursor);
      } catch (failure) {
        if (reading !== lastReading.current || handledRef.current(failure)) {
          return;
        }
        if (failure instanceof ApiError && failure.fields.some(({ field }) => field === 'term')) {
          setTermError(text.termRefused);
          termField.current?.focus();
        }
        setFailed({ cursor });
      }
    },
    [api],
  );

  useEffect(() => {
    void read(EVERYBODY, null);
  }, [read]);

  function submit(event: FormEvent) {
    event.preventDefault();
    const term = typed.term.trim();
    const length = codePoints(term);
    if (length > 0 && (length < MIN_TERM || length > MAX_TERM)) {
      setTermError(length < MIN_TERM ? text.termTooShort : text.termTooLong);
      termField.current?.focus();
      return;
    }
    setNotice(null);
    setTermError(null);
    void read({ state: typed.state, term }, null);
  }

  function clear() {
    setTyped(EVERYBODY);
    setNotice(null);
    setTermError(null);
    termField.current?.focus();
    void read(EVERYBODY, null);
  }

  /** The button leaves with the answer: the focus waits in the list. */
  function readFromTheList(cursor: string | null) {
    setNotice(null);
    list.current?.focus();
    void read(shown, cursor);
  }

  function gone() {
    setCorrecting(null);
    setBlocking(null);
    setNotice(text.gone);
    list.current?.focus();
    void read(shown, null);
  }

  /** The row as the API has it now, found by its whole wallet; the page, the filter and the focus stay. */
  async function changed(user: UserRow, done: string) {
    setCorrecting(null);
    setBlocking(null);
    setNotice(done);
    const reading = lastReading.current;
    try {
      const { items: found } = await api.searchUsers({ term: user.walletAddress, limit: 1 });
      const fresh = found.find((row) => row.userId === user.userId);
      if (fresh && reading === lastReading.current) {
        setItems(
          (before) => before && before.map((row) => (row.userId === fresh.userId ? fresh : row)),
        );
        return;
      }
    } catch (failure) {
      if (handledRef.current(failure)) {
        return;
      }
    }
    if (reading === lastReading.current) {
      // The rows leave while the list is read again: the focus waits in it.
      list.current?.focus();
      void read(shown, null);
    }
  }

  const searched = shown.state !== '' || shown.term !== '';
  return (
    <section aria-labelledby="users-title" className={pageClasses} data-testid="users-page">
      <form
        noValidate
        autoComplete="off"
        role="search"
        className="flex flex-wrap items-start gap-3"
        onSubmit={submit}
        data-testid="users-search-form"
      >
        <div className={cn(fieldClasses, 'grow-2 basis-64')}>
          <Label htmlFor="users-term">{text.search}</Label>
          <Input
            ref={termField}
            id="users-term"
            autoComplete="off"
            autoCapitalize="none"
            spellCheck={false}
            placeholder={text.searchPlaceholder}
            value={typed.term}
            aria-invalid={termError ? true : undefined}
            aria-describedby={termError ? 'users-term-error' : undefined}
            data-testid="users-term"
            onChange={(event) => {
              setTyped({ ...typed, term: event.target.value });
              setTermError(null);
            }}
          />
          {termError ? (
            <p
              id="users-term-error"
              role="alert"
              className={fieldErrorText}
              data-testid="users-term-error"
            >
              {termError}
            </p>
          ) : null}
        </div>
        <div className={cn(fieldClasses, 'grow basis-44')}>
          <Label htmlFor="users-state">{text.state}</Label>
          <select
            id="users-state"
            className={nativeControlClasses.select}
            value={typed.state}
            data-testid="users-state"
            onChange={(event) =>
              setTyped({ ...typed, state: event.target.value as Search['state'] })
            }
          >
            <option value="">{text.allStates}</option>
            {STATES.map((state) => (
              <option key={state} value={state}>
                {text.states[state]}
              </option>
            ))}
          </select>
        </div>
        <Button type="submit" className="self-end" data-testid="users-search">
          {text.search}
        </Button>
      </form>
      {/* Both regions exist before their text, so a screen reader announces it. */}
      <div role="status" className={notice ? undefined : 'sr-only'} data-testid="users-notice">
        {notice ? <p className={noticeClasses('default')}>{notice}</p> : null}
      </div>
      <section
        ref={list}
        tabIndex={-1}
        aria-label={text.title}
        className={cn(
          pageClasses,
          'rounded-lg outline-none focus-visible:ring-2 focus-visible:ring-ring',
        )}
        data-testid="users-list"
      >
        <p role="status" className={mutedText} data-testid="users-count">
          {items !== null && items.length > 0
            ? text.shown(count(items.length), next !== null)
            : null}
        </p>
        {items === null && !failed ? (
          <LoadingState testId="users-loading">{text.loading}</LoadingState>
        ) : null}
        {items !== null && items.length === 0 ? (
          <div role="status" className="grid gap-2" data-testid="users-empty">
            <h2 className={sectionTitleClasses}>{searched ? text.nobodyTitle : text.emptyTitle}</h2>
            <p className={mutedText}>{searched ? text.nobodyHelp : text.emptyHelp}</p>
            <div>
              {searched ? (
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  data-testid="users-clear"
                  onClick={clear}
                >
                  {text.clear}
                </Button>
              ) : (
                <Link
                  href="/convites"
                  className={buttonVariants({ variant: 'outline', size: 'sm' })}
                  data-testid="users-issue-invite"
                >
                  {text.issueInvite}
                </Link>
              )}
            </div>
          </div>
        ) : null}
        {items !== null && items.length > 0 ? (
          <TableScroll label={text.tableLabel} testId="users-scroll">
            <Table className={denseTableClasses} data-testid="users-table">
              <thead>
                <tr>
                  <th scope="col">{text.columns.person}</th>
                  <th scope="col">{text.columns.countryAndAge}</th>
                  <th scope="col">{text.columns.cpf}</th>
                  <th scope="col">{text.columns.walletAndEntry}</th>
                  <th scope="col">{text.columns.state}</th>
                  <th scope="col">{text.columns.actions}</th>
                </tr>
              </thead>
              <tbody>
                {items.map((user) => (
                  <Row
                    key={user.userId}
                    user={user}
                    timeZone={timeZone}
                    onCorrect={(button) => {
                      opener.current = button;
                      setNotice(null);
                      setCorrecting(user);
                    }}
                    onBlock={(action, button) => {
                      opener.current = button;
                      setNotice(null);
                      setBlocking({ user, action });
                    }}
                  />
                ))}
              </tbody>
            </Table>
          </TableScroll>
        ) : null}
        {failed ? (
          <div role="alert" className={noticeClasses('destructive')} data-testid="users-error">
            <p>
              <strong>{text.error}</strong>
            </p>
            <p>{text.errorHelp}</p>
            <Button
              type="button"
              variant="outline"
              size="sm"
              data-testid="users-retry"
              onClick={() => readFromTheList(failed.cursor)}
            >
              {text.retry}
            </Button>
          </div>
        ) : null}
        {next !== null && !failed ? (
          <Button
            type="button"
            variant="outline"
            className="w-fit"
            data-testid="users-more"
            onClick={() => readFromTheList(next)}
          >
            {text.more}
          </Button>
        ) : null}
      </section>
      {correcting ? (
        <CorrectRegistrationDialog
          user={correcting}
          returnFocusTo={opener.current}
          onFailure={handled}
          onClose={(left) => {
            if (left) {
              gone();
            } else {
              setCorrecting(null);
            }
          }}
          onCorrected={() => void changed(correcting, text.corrected)}
          onGone={gone}
        />
      ) : null}
      {blocking ? (
        <AccountBlockDialog
          action={blocking.action}
          userId={blocking.user.userId}
          person={personOf(blocking.user)}
          returnFocusTo={opener.current}
          onFailure={handled}
          onClose={() => setBlocking(null)}
          onDone={() => void changed(blocking.user, text.block[blocking.action].done)}
          onGone={gone}
        />
      ) : null}
    </section>
  );
}

/** The start and the end of a wallet: the whole one never appears in the administration. */
function shortWallet(address: string): string {
  const wallet = visibleText(address);
  return wallet.length > 12 ? `${wallet.slice(0, 4)}…${wallet.slice(-4)}` : wallet;
}

/** Who a button or a dialog is about: the name, or the short wallet without a registration. */
function personOf({ registration, walletAddress }: UserRow): string {
  return registration ? visibleText(registration.fullName) : shortWallet(walletAddress);
}

function Row({
  user,
  timeZone,
  onCorrect,
  onBlock,
}: {
  user: UserRow;
  timeZone: string;
  onCorrect: (button: HTMLElement) => void;
  onBlock: (action: BlockAction, button: HTMLElement) => void;
}) {
  const { registration } = user;
  const wallet = shortWallet(user.walletAddress);
  const person = personOf(user);
  const action: BlockAction = user.state === 'BLOCKED' ? 'unblock' : 'block';
  const name = registration ? visibleText(registration.fullName) : null;
  return (
    <tr data-user-id={user.userId} data-testid={`users-row-${user.userId}`}>
      <td data-testid="users-person">
        <strong className="font-semibold">{name ?? text.noRegistration}</strong>
        {registration ? (
          <span className="block text-xs text-muted-foreground">
            {visibleText(registration.email)}
          </span>
        ) : null}
      </td>
      <td className="whitespace-nowrap" data-testid="users-country">
        {registration ? countryName(registration.country) : text.noCountry}
        {registration ? (
          <span className="block text-xs text-muted-foreground">
            {text.age(count(registration.age))}
          </span>
        ) : null}
      </td>
      <td
        className={cn('whitespace-nowrap', registration?.cpfMasked && 'font-mono')}
        data-testid="users-cpf"
      >
        {registration
          ? (registration.cpfMasked ?? text.noCpf)
          : (text.withoutData[user.state] ?? text.noRegistration)}
      </td>
      <td className="whitespace-nowrap" data-testid="users-wallet">
        <span className="font-mono">{wallet}</span>
        <span className="block text-xs text-muted-foreground">
          {text.entered(day(user.createdAt, timeZone))}
        </span>
      </td>
      <td>
        <Badge variant={userVariant(user.state)} data-testid="users-state-badge">
          {text.states[user.state] ?? user.state}
        </Badge>
      </td>
      <td>
        <div className="grid justify-items-start gap-2">
          {registration ? (
            <Button
              type="button"
              variant="outline"
              size="sm"
              aria-label={text.correctOf(person)}
              data-testid={`users-correct-${user.userId}`}
              onClick={(event) => onCorrect(event.currentTarget)}
            >
              {text.correct}
            </Button>
          ) : null}
          {/* One button that changes: after the action the focus is still on it. */}
          <Button
            type="button"
            variant={action === 'block' ? 'destructive' : 'outline'}
            size="sm"
            aria-label={text.block[action].actionOf(person)}
            data-testid={`users-${action}-${user.userId}`}
            onClick={(event) => onBlock(action, event.currentTarget)}
          >
            {text.block[action].action}
          </Button>
        </div>
      </td>
    </tr>
  );
}
