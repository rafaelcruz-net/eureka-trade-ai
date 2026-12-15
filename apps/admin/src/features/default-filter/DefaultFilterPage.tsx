'use client';

import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react';
import { Dialog } from '@/components/Dialog';
import { LoadingState } from '@/components/LoadingState';
import {
  bodyText,
  bulletListClasses,
  denseTableClasses,
  dialogActionsClasses,
  fieldClasses,
  fieldErrorText,
  mutedText,
  noticeClasses,
  pageClasses,
  sectionTitleClasses,
} from '@/components/screen-classes';
import { TableScroll } from '@/components/TableScroll';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { cardClasses } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Table } from '@/components/ui/table';
import { cn } from '@/lib/utils';
import { useFailure } from '@/features/auth/use-failure';
import {
  FIELDS,
  MINIMUMS,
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
    <section
      aria-labelledby="default-filter-title"
      className={pageClasses}
      data-testid="default-filter-page"
    >
      {load === 'loading' ? (
        <LoadingState testId="default-filter-loading">{text.loading}</LoadingState>
      ) : null}
      {load === 'error' ? (
        <div
          role="alert"
          className={noticeClasses('destructive')}
          data-testid="default-filter-error"
        >
          <p>{text.error}</p>
          <Button
            type="button"
            size="sm"
            data-testid="default-filter-retry"
            onClick={() => void reload(false)}
          >
            {text.retry}
          </Button>
        </div>
      ) : null}
      {load === 'ready' && (!history || history.versions.length === 0) ? (
        <p className={mutedText} data-testid="default-filter-empty">
          {text.empty}
        </p>
      ) : null}
      {load === 'ready' && history && current && values ? (
        <>
          {/* 261213-canvas-fidelity U5 (Q8 C; BR6.1 to BR6.3; artboard AdminFiltro): the card of the version in force
              and the fixed notice leave (the notice of the next cycle stays inside the loosening dialog); the form has
              "Nova versão" with "Versão vigente: N" on its right, each label with its operator, and the history goes
              below it. */}
          <div className="grid min-w-0 items-start gap-6">
            <form
              className={cn(cardClasses, 'gap-4')}
              noValidate
              onSubmit={onSubmit}
              data-testid="default-filter-form"
            >
              <div className="flex flex-wrap items-baseline justify-between gap-2">
                <h2 className={sectionTitleClasses}>{text.formTitle}</h2>
                <p className={mutedText} data-testid="default-filter-current">
                  {text.currentTitle(current.version)}
                </p>
              </div>
              {FIELDS.map((field) => (
                <FieldInput
                  key={field}
                  field={field}
                  operator={operatorText(current, field)}
                  value={values[field]}
                  problem={problems[field]}
                  riskMax={history.riskBandLimit.mediumMax}
                  onChange={(value) => setValues({ ...values, [field]: value })}
                />
              ))}
              <Button
                type="submit"
                ref={saveButton}
                className="w-fit"
                disabled={saving}
                data-testid="default-filter-save"
              >
                {saving ? text.saving : text.save}
              </Button>
              {message ? (
                <p role="status" className={bodyText} data-testid="default-filter-message">
                  {message}
                </p>
              ) : null}
            </form>
            <History history={history} timeZone={timeZone} />
          </div>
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

/** BR4.11: the floor of a field (its fixed minimum, or the risk maximum read from the server), as help text. */
export function floorText(field: Field, riskMax: number): string {
  return field === 'RISK_SCORE' ? text.ceiling(String(riskMax)) : text.floor(MINIMUMS[field]);
}

/** 261213-canvas-fidelity U5 (BR6.2): "pelo menos" or "no máximo", from the operator of the field in force. */
function operatorText(version: DefaultFilterVersion, field: Field): string {
  const operator = version.rules.find((rule) => rule.field === field)?.operator;
  return operator ? text.operators[operator] : '';
}

function FieldInput({
  field,
  operator,
  value,
  problem,
  riskMax,
  onChange,
}: {
  field: Field;
  operator: string;
  value: string;
  problem: Problem | undefined;
  riskMax: number;
  onChange: (value: string) => void;
}) {
  const id = `default-filter-input-${field}`;
  const helpId = `default-filter-help-${field}`;
  const errorId = `default-filter-error-${field}`;
  // 261206-frontend-redesign U4 (BR4.11; AC4.2.2): the floor is help text linked to the field by aria-describedby,
  // and the error, when there is one, comes after it.
  return (
    <div className={fieldClasses}>
      {/* 261213-canvas-fidelity U5 (BR6.2; NFR10.4): the operator in brackets, discreet, part of the label. */}
      <Label htmlFor={id}>
        {text.fields[field]}
        {operator ? <span className="font-normal text-muted-foreground"> ({operator})</span> : null}
      </Label>
      <Input
        id={id}
        name={field}
        inputMode={field === 'LIQUIDITY' || field === 'VOLUME_24H' ? 'decimal' : 'numeric'}
        value={value}
        aria-invalid={problem ? true : undefined}
        aria-describedby={problem ? `${helpId} ${errorId}` : helpId}
        data-testid={id}
        onChange={(event) => onChange(event.target.value)}
      />
      <p id={helpId} className={mutedText} data-testid={helpId}>
        {floorText(field, riskMax)}
      </p>
      {problem ? (
        <p id={errorId} className={fieldErrorText} data-testid={errorId}>
          {problemText(problem)}
        </p>
      ) : null}
    </div>
  );
}

/** BR6.1: every version, newest first, with what changed from the version before it. */
function History({ history, timeZone }: { history: DefaultFilterHistory; timeZone: string }) {
  return (
    <section aria-labelledby="default-filter-history-title" className="grid min-w-0 gap-3">
      <h2 id="default-filter-history-title" className={sectionTitleClasses}>
        {text.historyTitle}
      </h2>
      {history.versions.length <= 1 ? (
        <p className={mutedText} data-testid="default-filter-history-empty">
          {text.historyEmpty}
        </p>
      ) : null}
      <TableScroll label={text.historyRegion} testId="default-filter-history">
        <Table className={denseTableClasses}>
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
                    {/* 261213-canvas-fidelity U5 (BR6.3): "vigente" in a neutral badge beside the number. */}
                    <span className="inline-flex flex-wrap items-center gap-2">
                      {version.version}
                      {version.version === history.current ? (
                        <Badge variant="neutral">{text.current}</Badge>
                      ) : null}
                    </span>
                  </td>
                  <td className="whitespace-nowrap">{dateTime(version.createdAt, timeZone)}</td>
                  <td>{text.author(version.createdBy)}</td>
                  <td className="min-w-48">{changes(version, previous)}</td>
                </tr>
              );
            })}
          </tbody>
        </Table>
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
        <p
          role="alert"
          className={noticeClasses('warning')}
          data-testid="default-filter-dialog-changed"
        >
          {text.dialog.changed}
        </p>
      ) : null}
      {confirmation.state === 'loading' ? (
        <p role="status" className={mutedText}>
          {text.dialog.loading}
        </p>
      ) : null}
      {confirmation.state === 'error' ? (
        <p role="alert" className={fieldErrorText} data-testid="default-filter-dialog-error">
          {text.dialog.error}
        </p>
      ) : null}
      {confirmation.state === 'ready' ? (
        <>
          <p className={bodyText}>{text.dialog.intro}</p>
          <ul className={bulletListClasses}>
            <li data-testid="default-filter-dialog-paper">
              {text.dialog.paper(count(confirmation.affected.paper))}
            </li>
            <li data-testid="default-filter-dialog-real">
              {text.dialog.real(count(confirmation.affected.real))}
            </li>
          </ul>
          <p className={noticeClasses('warning')}>{text.nextCycle}</p>
        </>
      ) : null}
      <div className={dialogActionsClasses}>
        <Button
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
        </Button>{' '}
        <Button
          type="button"
          variant="outline"
          data-testid="default-filter-dialog-cancel"
          onClick={onCancel}
        >
          {text.dialog.cancel}
        </Button>
      </div>
    </Dialog>
  );
}
