'use client';

import { useState } from 'react';
import type { DefaultFilterRule } from '@/lib/api/guest-api';
import { formatDecimal } from '@/lib/format/format';
import {
  dividedListClasses,
  fieldErrorText,
  fieldsetClasses,
  legendClasses,
  mutedText,
  noticeClasses,
  optionCardClasses,
} from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { fieldClasses as fieldInputClasses } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { nativeControlClasses } from '@/components/ui/native-controls';
import { cn } from '@/lib/utils';
import { botMessages } from '@/features/bots/messages';
import type { FilterLoad } from '@/features/bots/useDefaultFilter';
import type { FieldErrors, SelectionDraft } from '@/features/bots/validation';

const text = botMessages.discovery;
const KINDS = ['DISCOVERY', 'CUSTOM_RULES', 'TOKENS'] as const;
export type Kind = (typeof KINDS)[number];

/** The selection of the screens: always with its kind (a bot of before the U1 has it derived by the API). */
export type KindedSelection = SelectionDraft & { kind: Kind };

/** BR1.1: a new bot starts in the automatic discovery. */
export const NEW_SELECTION: KindedSelection = { kind: 'DISCOVERY', tokens: [], rules: [] };

/** BR4.4: the kind of a stored selection, derived when the answer has none (an api before the U1). */
export function kindOf(selection: { kind?: string; tokens?: unknown[]; rules?: unknown[] }): Kind {
  if (
    selection.kind === 'DISCOVERY' ||
    selection.kind === 'CUSTOM_RULES' ||
    selection.kind === 'TOKENS'
  ) {
    return selection.kind;
  }
  if ((selection.tokens ?? []).length > 0) {
    return 'TOKENS';
  }
  return (selection.rules ?? []).length > 0 ? 'CUSTOM_RULES' : 'DISCOVERY';
}

/**
 * BR5.3: "Continuar" waits for the default filter in DISCOVERY (an error blocks it until "Tentar de novo" works);
 * CUSTOM_RULES needs a rule and TOKENS a token.
 */
export function selectionReady(selection: KindedSelection, filter: FilterLoad): boolean {
  switch (selection.kind) {
    case 'DISCOVERY':
      return filter.kind === 'ready';
    case 'CUSTOM_RULES':
      return selection.rules.length > 0;
    default:
      return selection.tokens.length > 0;
  }
}

/** The sentence that says why "Continuar" is unavailable, or null when it is available. */
export function blockedReason(selection: KindedSelection, filter: FilterLoad): string | null {
  if (selectionReady(selection, filter)) {
    return null;
  }
  switch (selection.kind) {
    case 'DISCOVERY':
      return text.filterBlocks;
    case 'CUSTOM_RULES':
      return text.rulesNeeded;
    default:
      return text.tokensNeeded;
  }
}

/**
 * BR4.2: changing the kind keeps only what the new kind uses: DISCOVERY drops tokens and rules, CUSTOM_RULES drops
 * the tokens, TOKENS drops the rules.
 */
export function withKind(selection: KindedSelection, kind: Kind): KindedSelection {
  switch (kind) {
    case 'DISCOVERY':
      return { kind, tokens: [], rules: [] };
    case 'CUSTOM_RULES':
      return { kind, tokens: [], rules: selection.rules };
    default:
      return { kind, tokens: selection.tokens, rules: [] };
  }
}

/** BR5.1: the rules in the fixed order of the five fields, each with its name, condition, value and unit. */
export function FilterRuleList({
  rules,
  testId,
}: {
  rules: { field: string; operator: string; value: string }[];
  testId: string;
}) {
  const ordered = [...rules].sort(
    (a, b) => text.fieldOrder.indexOf(a.field) - text.fieldOrder.indexOf(b.field),
  );
  return (
    <ul className="my-0 grid list-disc gap-1 pl-5 text-sm" data-testid={testId}>
      {ordered.map((rule) => (
        <li key={`${rule.field}-${rule.operator}`} data-testid={`${testId}-${rule.field}`}>
          {text.rule(
            text.fields[rule.field] ?? rule.field,
            rule.operator,
            formatDecimal(rule.value),
            text.units[rule.field] ?? '',
          )}
        </li>
      ))}
    </ul>
  );
}

/** The default filter in force: loading, error with "Tentar de novo", or its version and five rules (BR1.5). */
export function DefaultFilterView({
  load,
  onRetry,
  testId,
}: {
  load: FilterLoad;
  onRetry: () => void;
  testId: string;
}) {
  if (load.kind === 'loading') {
    return (
      <p role="status" data-testid={`${testId}-loading`}>
        {text.filterLoading}
      </p>
    );
  }
  if (load.kind === 'error') {
    return (
      <div role="alert" className={noticeClasses('destructive')} data-testid={`${testId}-error`}>
        <p>{text.filterError}</p>
        <button
          type="button"
          className={buttonVariants({ variant: 'outline', size: 'sm' })}
          data-testid={`${testId}-retry`}
          onClick={onRetry}
        >
          {botMessages.retry}
        </button>
      </div>
    );
  }
  return (
    <div data-testid={testId}>
      <p data-testid={`${testId}-version`}>{text.defaultFilter(load.filter.version)}</p>
      <FilterRuleList rules={load.filter.rules as DefaultFilterRule[]} testId={`${testId}-rules`} />
    </div>
  );
}

/**
 * The selection of a bot (261201-bot-delete-discovery U1; US1.1, US1.4; BR1.1, BR1.2, BR4.1, BR4.2, BR5.1, BR5.3,
 * BR5.4): "Descoberta automática" with the five rules of the default filter, "Usar meus filtros" with 1 to 5 rules
 * (one per field), or "Escolher tokens" with up to 10 mints. Used by the wizard and by the edit dialog of the bot
 * screen; every control has a visible label and a test id, and works with the keyboard.
 */
export function SelectionStep({
  selection,
  errors,
  filter,
  onRetryFilter,
  onChange,
  idPrefix,
  discoveryAvailable = true,
}: {
  selection: KindedSelection;
  errors: FieldErrors;
  filter: FilterLoad;
  onRetryFilter: () => void;
  onChange: (selection: KindedSelection) => void;
  idPrefix: string;
  /** BR1.3: false for a bot of the REAL mode until the U3; the option stays visible, disabled, with the reason. */
  discoveryAvailable?: boolean;
}) {
  return (
    <div className="grid gap-3" data-testid={`${idPrefix}-selection`}>
      <fieldset className={fieldsetClasses}>
        <legend className={legendClasses}>{text.kindLegend}</legend>
        {KINDS.map((kind) => {
          const id = `${idPrefix}-kind-${kind}`;
          const unavailable = kind === 'DISCOVERY' && !discoveryAvailable;
          return (
            // 261210-restyle-v2 U2 (W5, W6; BR2.1): each kind in an option card of WebBotNovo, the radio still native.
            <div key={kind} className={optionCardClasses}>
              <input
                className={nativeControlClasses.radio}
                type="radio"
                id={id}
                name={`${idPrefix}-kind`}
                value={kind}
                checked={selection.kind === kind}
                disabled={unavailable}
                aria-describedby={`${id}-help`}
                data-testid={id}
                onChange={() => onChange(withKind(selection, kind))}
              />{' '}
              <label htmlFor={id}>{text.kinds[kind]}</label>
              <p id={`${id}-help`} className={mutedText}>
                {unavailable ? text.realUnavailable : text.kindHelp[kind]}
              </p>
            </div>
          );
        })}
      </fieldset>
      {errors['tokenSelection.kind'] && (
        <p className={fieldErrorText} data-testid={`${idPrefix}-kind-error`}>
          {errors['tokenSelection.kind']}
        </p>
      )}
      {selection.kind === 'DISCOVERY' && (
        <DefaultFilterView load={filter} onRetry={onRetryFilter} testId={`${idPrefix}-filter`} />
      )}
      {selection.kind === 'CUSTOM_RULES' && (
        <RulesEditor
          selection={selection}
          errors={errors}
          onChange={onChange}
          idPrefix={idPrefix}
        />
      )}
      {selection.kind === 'TOKENS' && (
        <TokensEditor
          selection={selection}
          errors={errors}
          onChange={onChange}
          idPrefix={idPrefix}
        />
      )}
    </div>
  );
}

/** BR4.1: 1 to 5 rules, at most one per field; a new rule takes the first field still free. */
function RulesEditor({
  selection,
  errors,
  onChange,
  idPrefix,
}: {
  selection: KindedSelection;
  errors: FieldErrors;
  onChange: (selection: KindedSelection) => void;
  idPrefix: string;
}) {
  const used = new Set(selection.rules.map((rule) => rule.field));
  const free = text.fieldOrder.find((field) => !used.has(field));
  return (
    <fieldset className={fieldsetClasses} data-testid={`${idPrefix}-rules`}>
      <legend className={legendClasses}>{text.ownFilters}</legend>
      <p className={mutedText}>{text.rulesHelp}</p>
      {errors['tokenSelection.rules'] && (
        <p className={fieldErrorText} data-testid={`${idPrefix}-rules-error`}>
          {errors['tokenSelection.rules']}
        </p>
      )}
      {selection.rules.map((rule, index) => {
        const base = `${idPrefix}-rule-${index}`;
        const fieldError =
          errors[`tokenSelection.rules[${index}].field`] ??
          errors[`tokenSelection.rules[${index}].value`];
        return (
          <div
            key={index}
            className="grid max-w-md min-w-0 justify-items-start gap-2 rounded-md border border-border p-3 [&>input]:w-full [&>label]:text-sm [&>label]:font-medium [&>select]:w-full"
            data-testid={base}
          >
            <label htmlFor={`${base}-field`}>{botMessages.wizard.ruleField}</label>
            <select
              className={nativeControlClasses.select}
              id={`${base}-field`}
              value={rule.field}
              data-testid={`${base}-field`}
              onChange={(event) =>
                onChange(updateRule(selection, index, { field: event.target.value }))
              }
            >
              {text.fieldOrder.map((field) => (
                <option key={field} value={field}>
                  {text.fields[field]} ({text.units[field]})
                </option>
              ))}
            </select>
            <label htmlFor={`${base}-operator`}>{botMessages.wizard.ruleOperator}</label>
            <select
              className={nativeControlClasses.select}
              id={`${base}-operator`}
              value={rule.operator}
              data-testid={`${base}-operator`}
              onChange={(event) =>
                onChange(updateRule(selection, index, { operator: event.target.value }))
              }
            >
              <option value="GTE">{botMessages.wizard.operators.GTE}</option>
              <option value="LTE">{botMessages.wizard.operators.LTE}</option>
            </select>
            <label htmlFor={`${base}-value`}>{botMessages.wizard.ruleValue}</label>
            <input
              className={fieldInputClasses}
              id={`${base}-value`}
              inputMode="decimal"
              value={rule.value}
              aria-invalid={fieldError ? true : undefined}
              aria-describedby={fieldError ? `${base}-error` : undefined}
              data-testid={`${base}-value`}
              onChange={(event) =>
                onChange(updateRule(selection, index, { value: event.target.value }))
              }
            />
            {fieldError && (
              <p id={`${base}-error`} className={fieldErrorText} data-testid={`${base}-error`}>
                {fieldError}
              </p>
            )}
            <button
              type="button"
              className={buttonVariants({ variant: 'outline', size: 'sm' })}
              data-testid={`${base}-remove`}
              onClick={() =>
                onChange({ ...selection, rules: selection.rules.filter((_, i) => i !== index) })
              }
            >
              {botMessages.wizard.removeRule}
            </button>
          </div>
        );
      })}
      <button
        type="button"
        className={buttonVariants({ variant: 'outline', size: 'sm' })}
        data-testid={`${idPrefix}-add-rule`}
        disabled={selection.rules.length >= 5 || free === undefined}
        onClick={() =>
          onChange({
            ...selection,
            rules: [
              ...selection.rules,
              {
                field: free ?? 'LIQUIDITY',
                operator: free === 'RISK_SCORE' ? 'LTE' : 'GTE',
                value: '0',
              },
            ],
          })
        }
      >
        {text.addRule}
      </button>
    </fieldset>
  );
}

/** Up to 10 mints of the Solana network, without repetition. */
function TokensEditor({
  selection,
  errors,
  onChange,
  idPrefix,
}: {
  selection: KindedSelection;
  errors: FieldErrors;
  onChange: (selection: KindedSelection) => void;
  idPrefix: string;
}) {
  const [mint, setMint] = useState('');
  return (
    <fieldset className={fieldsetClasses} data-testid={`${idPrefix}-tokens`}>
      <legend className={legendClasses}>{text.chosenTokens}</legend>
      {errors['tokenSelection.tokens'] && (
        <p className={fieldErrorText} data-testid={`${idPrefix}-tokens-error`}>
          {errors['tokenSelection.tokens']}
        </p>
      )}
      <ul className={dividedListClasses}>
        {selection.tokens.map((token, index) => (
          <li key={token.mint} className="flex flex-wrap items-center gap-2 py-2">
            <span
              data-testid={`${idPrefix}-token-${index}`}
              className="font-mono text-xs break-all"
            >
              {token.mint}
            </span>{' '}
            <button
              type="button"
              className={buttonVariants({ variant: 'outline', size: 'sm' })}
              data-testid={`${idPrefix}-token-remove-${index}`}
              onClick={() =>
                onChange({ ...selection, tokens: selection.tokens.filter((_, i) => i !== index) })
              }
            >
              {botMessages.wizard.removeToken}
            </button>
            {errors[`tokenSelection.tokens[${index}].mint`] && (
              <span className={fieldErrorText}>
                {' '}
                {errors[`tokenSelection.tokens[${index}].mint`]}
              </span>
            )}
          </li>
        ))}
      </ul>
      <Label htmlFor={`${idPrefix}-mint`}>{botMessages.wizard.tokenMint}</Label>
      <input
        className={cn(fieldInputClasses, 'max-w-md')}
        id={`${idPrefix}-mint`}
        value={mint}
        data-testid={`${idPrefix}-mint`}
        onChange={(event) => setMint(event.target.value)}
      />
      <button
        type="button"
        className={buttonVariants({ variant: 'outline', size: 'sm' })}
        data-testid={`${idPrefix}-add-token`}
        disabled={mint.trim().length === 0 || selection.tokens.length >= 10}
        onClick={() => {
          onChange({
            ...selection,
            tokens: [...selection.tokens, { chain: 'solana', mint: mint.trim() }],
          });
          setMint('');
        }}
      >
        {botMessages.wizard.addToken}
      </button>
    </fieldset>
  );
}

function updateRule(
  selection: KindedSelection,
  index: number,
  change: Partial<SelectionDraft['rules'][number]>,
): KindedSelection {
  return {
    ...selection,
    rules: selection.rules.map((rule, i) => (i === index ? { ...rule, ...change } : rule)),
  };
}
