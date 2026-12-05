'use client';

import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react';
import { Dialog } from '@/components/Dialog';
import { TableScroll } from '@/components/TableScroll';
import { useFailure } from '@/features/auth/use-failure';
import {
  FIELDS,
  check,
  loosens,
  rulesOf,
  valuesOf,
  type Field,
  type FilterValues,
  type Problem,
} from '@/features/default-filter/filter-values';
import { useApi } from '@/lib/api/ApiProvider';
import type {
  AffectedBots,
  DefaultFilterHistory,
  DefaultFilterVersion,
  DefaultFilterViolation,
} from '@/lib/api/admin-api';
import { ApiError } from '@/lib/api/client';
import { browserTimeZone, count, dateTime } from '@/lib/format';
import { messages } from '@/lib/i18n/messages';

const text = messages.defaultFilter;

type Load = 'loading' | 'error' | 'ready';

type Confirmation =
  | { state: 'loading'; changed: boolean }
  | { state: 'error'; changed: boolean }
  | { state: 'ready'; changed: boolean; affected: AffectedBots };

/**
 * Screen M9 of 261201-bot-delete-discovery U5 (F1 to F4; BR6.1 to BR6.3, BR6.5): the version in force with its five
 * rules, the form filled with them, the fixed note about the next cycle and the whole history. The screen checks the
 * numbers and the minimums first (the risk maximum comes from the server); a change that loosens any field first shows
 * the PAPER and REAL counts on separate lines, never summed. Every attempt to save sends a NEW Idempotency-Key.
 */
export function DefaultFilterPage({ timeZone = browserTimeZone() }: { timeZone?: string }) {
  const api = useApi();
  const handled = useFailure();
  const [load, setLoad] = useState<Load>('loading');
  const [history, setHistory] = useState<DefaultFilterHistory | null>(null);
  const [values, setValues] = useState<FilterValues | null>(null);
  const [problems, setProblems] = useState<Partial<Record<Field, Problem>>>({});
  const [message, setMessage] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [confirmation, setConfirmation] = useState<Confirmation | null>(null);
  const saveButton = useRef<HTMLButtonElement>(null);

  const reload = useCallback(
    async (keepTyped: boolean) => {
      try {
        const read = await api.listDefaultFilterVersions();
        setHistory(read);
        const current = read.versions.find((version) => version.version === read.current);
        if (!keepTyped && current) {
          setValues(valuesOf(current.rules));
        }
        setLoad('ready');
      } catch (failure) {
        if (!handled(failure)) {
          setLoad('error');
        }
      }
    },
    [api, handled],
  );

  useEffect(() => {
    void reload(false);
  }, [reload]);

  const current = history?.versions.find((version) => version.version === history.current);

  async function send(affected?: AffectedBots) {
    if (!history || !values) {
      return;
    }
    setSaving(true);
    try {
      const created = await api.createDefaultFilterVersion(
        {
          baseVersion: history.current,
          rules: rulesOf(values),
          ...(affected
            ? { confirmedAffected: { paper: affected.paper, real: affected.real } }
            : {}),
        },
        api.newKey(),
      );
      setConfirmation(null);
      setProblems({});
      setMessage(text.created(created.version));
      await reload(false);
    } catch (failure) {
      await refused(failure);
    } finally {
      setSaving(false);
    }
  }

  /** F4: each code of the server in its place; nothing is invented. */
  async function refused(failure: unknown) {
    if (handled(failure)) {
      return;
    }
    const code = failure instanceof ApiError ? failure.code : '';
    const problem = failure instanceof ApiError ? failure.problem : {};
    if (code === 'AFFECTED_COUNT_CHANGED' && isCount(problem.affected)) {
      setConfirmation({ state: 'ready', changed: true, affected: problem.affected });
      return;
    }
    setConfirmation(null);
    if (code === 'FILTER_INVALID' || code === 'FILTER_BELOW_MINIMUM') {
      setProblems(fromServer(problem.violations));
      setMessage(text.invalid);
    } else if (code === 'FILTER_UNCHANGED') {
      setMessage(text.unchanged);
    } else if (code === 'FILTER_VERSION_CONFLICT') {
      setMessage(text.conflict);
      await reload(true);
    } else {
      setMessage(text.unavailable);
    }
  }

  async function openConfirmation(changed: boolean) {
    setConfirmation({ state: 'loading', changed });
    try {
      const affected = await api.getAffectedBots();
      setConfirmation({ state: 'ready', changed, affected });
    } catch (failure) {
      if (!handled(failure)) {
        setConfirmation({ state: 'error', changed });
      }
    }
  }

  function onSubmit(event: FormEvent) {
    event.preventDefault();
    if (!history || !values || !current) {
      return;
    }
    setMessage(null);
    const found = check(values, history.riskBandLimit.mediumMax);
    setProblems(found);
    if (Object.keys(found).length > 0) {
      setMessage(text.invalid);
      return;
    }
    if (loosens(values, valuesOf(current.rules))) {
      void openConfirmation(false);
      return;
    }
    void send();
  }

  return (
    <section aria-labelledby="default-filter-title" data-testid="default-filter-page">
      <h1 id="default-filter-title">{text.title}</h1>
      {load === 'loading' ? (
        <p role="status" data-testid="default-filter-loading">
          {text.loading}
        </p>
      ) : null}
      {load === 'error' ? (
        <div role="alert" data-testid="default-filter-error">
          <p className="field-error">{text.error}</p>
          <button
            type="button"
            data-testid="default-filter-retry"
            onClick={() => void reload(false)}
          >
            {text.retry}
          </button>
        </div>
      ) : null}
      {load === 'ready' && (!history || history.versions.length === 0) ? (
        <p data-testid="default-filter-empty">{text.empty}</p>
      ) : null}
      {load === 'ready' && history && current && values ? (
        <>
          <CurrentVersion version={current} />
          <p className="notice" data-testid="default-filter-next-cycle">
            {text.nextCycle}
          </p>
          <form
            className="filter-form"
            noValidate
            onSubmit={onSubmit}
            data-testid="default-filter-form"
          >
            <h2>{text.formTitle}</h2>
            {FIELDS.map((field) => (
              <FieldInput
                key={field}
                field={field}
                value={values[field]}
                problem={problems[field]}
                onChange={(value) => setValues({ ...values, [field]: value })}
              />
            ))}
            <button
              type="submit"
              ref={saveButton}
              disabled={saving}
              data-testid="default-filter-save"
            >
              {saving ? text.saving : text.save}
            </button>
            {message ? (
              <p role="status" data-testid="default-filter-message">
                {message}
              </p>
            ) : null}
          </form>
          <History history={history} timeZone={timeZone} />
        </>
      ) : null}
      {confirmation ? (
        <ConfirmDialog
          confirmation={confirmation}
          saving={saving}
          returnFocusTo={saveButton.current}
          onCancel={() => setConfirmation(null)}
          onConfirm={(affected) => void send(affected)}
        />
      ) : null}
    </section>
  );
}

function isCount(value: unknown): value is AffectedBots {
  return (
    typeof value === 'object' &&
    value !== null &&
    typeof (value as AffectedBots).paper === 'number' &&
    typeof (value as AffectedBots).real === 'number'
  );
}

/** The violations of the server, on their fields (an unknown field goes to the top message only). */
function fromServer(violations: unknown): Partial<Record<Field, Problem>> {
  const problems: Partial<Record<Field, Problem>> = {};
  if (!Array.isArray(violations)) {
    return problems;
  }
  for (const violation of violations as DefaultFilterViolation[]) {
    if (!(FIELDS as readonly string[]).includes(violation.field)) {
      continue;
    }
    const field = violation.field as Field;
    if (violation.problem === 'BELOW_MINIMUM' && violation.minimum) {
      problems[field] = {
        kind: field === 'RISK_SCORE' ? 'maximum' : 'minimum',
        bound: violation.minimum,
      };
    } else {
      problems[field] = {
        kind: field === 'LIQUIDITY' || field === 'VOLUME_24H' ? 'invalid' : 'whole',
      };
    }
  }
  return problems;
}

function problemText(problem: Problem): string {
  switch (problem.kind) {
    case 'invalid':
      return text.invalidNumber;
    case 'whole':
      return text.wholeNumber;
    case 'minimum':
      return text.belowMinimum(problem.bound);
    case 'maximum':
      return text.aboveMaximum(problem.bound);
  }
}

function FieldInput({
  field,
  value,
  problem,
  onChange,
}: {
  field: Field;
  value: string;
  problem: Problem | undefined;
  onChange: (value: string) => void;
}) {
  const id = `default-filter-input-${field}`;
  const errorId = `default-filter-error-${field}`;
  return (
    <div>
      <label htmlFor={id}>{text.fields[field]}</label>
      <input
        id={id}
        name={field}
        inputMode={field === 'LIQUIDITY' || field === 'VOLUME_24H' ? 'decimal' : 'numeric'}
        value={value}
        aria-invalid={problem ? true : undefined}
        aria-describedby={problem ? errorId : undefined}
        data-testid={id}
        onChange={(event) => onChange(event.target.value)}
      />
      {problem ? (
        <p id={errorId} className="field-error" data-testid={errorId}>
          {problemText(problem)}
        </p>
      ) : null}
    </div>
  );
}

function CurrentVersion({ version }: { version: DefaultFilterVersion }) {
  return (
    <div className="filter-current" data-testid="default-filter-current">
      <h2>{text.currentTitle(version.version)}</h2>
      <ul>
        {version.rules.map((rule) => (
          <li key={rule.field} data-testid={`default-filter-current-${rule.field}`}>
            {text.rule(
              text.fields[rule.field] ?? rule.field,
              text.operators[rule.operator] ?? '',
              rule.value,
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}

/** BR6.1: every version, newest first, with what changed from the version before it. */
function History({ history, timeZone }: { history: DefaultFilterHistory; timeZone: string }) {
  return (
    <section aria-labelledby="default-filter-history-title">
      <h2 id="default-filter-history-title">{text.historyTitle}</h2>
      {history.versions.length <= 1 ? (
        <p data-testid="default-filter-history-empty">{text.historyEmpty}</p>
      ) : null}
      <TableScroll label={text.historyRegion} testId="default-filter-history">
        <table>
          <thead>
            <tr>
              <th scope="col">{text.columns.version}</th>
              <th scope="col">{text.columns.createdAt}</th>
              <th scope="col">{text.columns.author}</th>
              <th scope="col">{text.columns.changes}</th>
            </tr>
          </thead>
          <tbody>
            {history.versions.map((version, index) => {
              const previous = history.versions[index + 1];
              return (
                <tr
                  key={version.version}
                  data-testid={`default-filter-history-row-${version.version}`}
                >
                  <td>
                    {version.version}
                    {version.version === history.current ? ` (${text.current})` : ''}
                  </td>
                  <td>{dateTime(version.createdAt, timeZone)}</td>
                  <td>{text.author(version.createdBy)}</td>
                  <td>{changes(version, previous)}</td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </TableScroll>
    </section>
  );
}

function changes(
  version: DefaultFilterVersion,
  previous: DefaultFilterVersion | undefined,
): string {
  if (!previous) {
    return text.noChange;
  }
  const after = valuesOf(version.rules);
  const before = valuesOf(previous.rules);
  return FIELDS.filter((field) => after[field] !== before[field])
    .map((field) => text.change(text.fields[field] ?? field, before[field], after[field]))
    .join('; ');
}

/** BR6.3: the two counts on separate lines and no total; Esc or Cancelar writes nothing. */
function ConfirmDialog({
  confirmation,
  saving,
  returnFocusTo,
  onCancel,
  onConfirm,
}: {
  confirmation: Confirmation;
  saving: boolean;
  returnFocusTo: HTMLElement | null;
  onCancel: () => void;
  onConfirm: (affected: AffectedBots) => void;
}) {
  return (
    <Dialog
      title={text.dialog.title}
      testId="default-filter-dialog"
      onClose={onCancel}
      returnFocusTo={returnFocusTo}
    >
      {confirmation.changed ? (
        <p role="alert" data-testid="default-filter-dialog-changed">
          {text.dialog.changed}
        </p>
      ) : null}
      {confirmation.state === 'loading' ? <p role="status">{text.dialog.loading}</p> : null}
      {confirmation.state === 'error' ? (
        <p role="alert" className="field-error" data-testid="default-filter-dialog-error">
          {text.dialog.error}
        </p>
      ) : null}
      {confirmation.state === 'ready' ? (
        <>
          <p>{text.dialog.intro}</p>
          <ul>
            <li data-testid="default-filter-dialog-paper">
              {text.dialog.paper(count(confirmation.affected.paper))}
            </li>
            <li data-testid="default-filter-dialog-real">
              {text.dialog.real(count(confirmation.affected.real))}
            </li>
          </ul>
          <p className="notice">{text.nextCycle}</p>
        </>
      ) : null}
      <button
        type="button"
        disabled={confirmation.state !== 'ready' || saving}
        data-testid="default-filter-dialog-confirm"
        onClick={() => {
          if (confirmation.state === 'ready') {
            onConfirm(confirmation.affected);
          }
        }}
      >
        {text.dialog.confirm}
      </button>{' '}
      <button
        type="button"
        className="secondary"
        data-testid="default-filter-dialog-cancel"
        onClick={onCancel}
      >
        {text.dialog.cancel}
      </button>
    </Dialog>
  );
}
