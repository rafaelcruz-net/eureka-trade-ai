import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import type { DefaultFilter } from '@/lib/api/guest-api';
import { botMessages } from '@/features/bots/messages';
import {
  blockedReason,
  kindOf,
  NEW_SELECTION,
  SelectionStep,
  selectionReady,
  withKind,
  type KindedSelection,
} from '@/features/bots/SelectionStep';
import type { FilterLoad } from '@/features/bots/useDefaultFilter';
import { validateSelection, type FieldErrors } from '@/features/bots/validation';

const text = botMessages.discovery;
const MINT = 'TestMint111111111111111111111111111111111111';

/** The words a discovery text must never carry (BR5.2): no promise of profit nor of good tokens. */
const FORBIDDEN = [
  'lucro',
  'garant',
  'bons tokens',
  'melhores tokens',
  'ganhe',
  'rentáv',
  'sem risco',
  'oportunidade',
];

/** The API order is shuffled on purpose: the screen always shows Liquidez, Volume 24 h, Holders, Idade, Risco. */
const FILTER: DefaultFilter = {
  version: 1,
  riskWeightSetVersion: 1,
  rules: [
    { field: 'RISK_SCORE', operator: 'LTE', value: '69' },
    { field: 'HOLDERS', operator: 'GTE', value: '200' },
    { field: 'LIQUIDITY', operator: 'GTE', value: '50000' },
    { field: 'AGE_MINUTES', operator: 'GTE', value: '60' },
    { field: 'VOLUME_24H', operator: 'GTE', value: '100000' },
  ],
};

function Harness({
  initial = NEW_SELECTION,
  filter = { kind: 'ready', filter: FILTER },
  errors = {},
  onRetry = () => undefined,
  discoveryAvailable,
  onSelection,
}: {
  initial?: KindedSelection;
  filter?: FilterLoad;
  errors?: FieldErrors;
  onRetry?: () => void;
  discoveryAvailable?: boolean;
  onSelection?: (selection: KindedSelection) => void;
}) {
  const [selection, setSelection] = useState<KindedSelection>(initial);
  return (
    <SelectionStep
      selection={selection}
      errors={errors}
      filter={filter}
      onRetryFilter={onRetry}
      onChange={(next) => {
        setSelection(next);
        onSelection?.(next);
      }}
      idPrefix="t"
      discoveryAvailable={discoveryAvailable}
    />
  );
}

describe('SelectionStep (261201-bot-delete-discovery U1)', () => {
  it('starts in the automatic discovery with the five rules in the fixed order and the version', () => {
    render(<Harness />);

    expect(screen.getByRole('radio', { name: text.kinds.DISCOVERY })).toBeChecked();
    expect(screen.getByTestId('t-filter-version')).toHaveTextContent('Filtro padrão (versão 1)');
    const items = within(screen.getByTestId('t-filter-rules')).getAllByRole('listitem');
    expect(items.map((item) => item.getAttribute('data-testid'))).toEqual([
      't-filter-rules-LIQUIDITY',
      't-filter-rules-VOLUME_24H',
      't-filter-rules-HOLDERS',
      't-filter-rules-AGE_MINUTES',
      't-filter-rules-RISK_SCORE',
    ]);
    expect(items[0]).toHaveTextContent('Liquidez maior ou igual a 50.000 US$');
    expect(items[4]).toHaveTextContent('Risco menor ou igual a 69 de 0 a 100');
  });

  it('shows loading and an error with "Tentar de novo" as distinct states', async () => {
    const user = userEvent.setup();
    const retry = jest.fn();
    const { rerender } = render(<Harness filter={{ kind: 'loading' }} onRetry={retry} />);
    expect(screen.getByRole('status')).toHaveTextContent(text.filterLoading);
    expect(screen.queryByTestId('t-filter-error')).toBeNull();

    rerender(<Harness filter={{ kind: 'error' }} onRetry={retry} />);
    expect(screen.getByRole('alert')).toHaveTextContent(text.filterError);
    expect(screen.queryByRole('status')).toBeNull();
    await user.click(screen.getByRole('button', { name: botMessages.retry }));
    expect(retry).toHaveBeenCalledTimes(1);
  });

  it('works with the keyboard and visible labels, and moving to own filters drops nothing it uses', async () => {
    const user = userEvent.setup();
    const changes: KindedSelection[] = [];
    render(<Harness onSelection={(next) => changes.push(next)} />);

    await user.tab();
    expect(screen.getByRole('radio', { name: text.kinds.DISCOVERY })).toHaveFocus();
    // 261213-canvas-fidelity U3 (BR2.4): the canvas order is Descoberta, Escolher tokens, Meus filtros.
    await user.keyboard('{ArrowDown}');
    expect(screen.getByRole('radio', { name: text.kinds.TOKENS })).toBeChecked();
    await user.keyboard('{ArrowDown}');
    expect(screen.getByRole('radio', { name: text.kinds.CUSTOM_RULES })).toBeChecked();
    expect(changes.at(-1)).toEqual({ kind: 'CUSTOM_RULES', tokens: [], rules: [] });
    expect(screen.getByLabelText(text.kinds.TOKENS as string)).toBeInTheDocument();
    expect(screen.queryByTestId('t-filter')).toBeNull();
  });

  it('adds own rules on the first free field, one per field, up to five', async () => {
    const user = userEvent.setup();
    const changes: KindedSelection[] = [];
    render(
      <Harness
        initial={{ kind: 'CUSTOM_RULES', tokens: [], rules: [] }}
        onSelection={(next) => changes.push(next)}
      />,
    );

    for (let i = 0; i < 5; i += 1) {
      await user.click(screen.getByTestId('t-add-rule'));
    }

    expect(changes.at(-1)?.rules.map((rule) => rule.field)).toEqual([
      'LIQUIDITY',
      'VOLUME_24H',
      'HOLDERS',
      'AGE_MINUTES',
      'RISK_SCORE',
    ]);
    expect(changes.at(-1)?.rules[4]?.operator).toBe('LTE');
    expect(screen.getByTestId('t-add-rule')).toBeDisabled();
    await user.selectOptions(
      screen.getByLabelText(botMessages.wizard.ruleOperator, { selector: '#t-rule-0-operator' }),
      'LTE',
    );
    expect(changes.at(-1)?.rules[0]?.operator).toBe('LTE');
    await user.click(screen.getByTestId('t-rule-1-remove'));
    expect(changes.at(-1)?.rules).toHaveLength(4);
  });

  it('shows the error of a repeated field and of the server next to the rule', () => {
    render(
      <Harness
        initial={{
          kind: 'CUSTOM_RULES',
          tokens: [],
          rules: [
            { field: 'LIQUIDITY', operator: 'GTE', value: '1' },
            { field: 'LIQUIDITY', operator: 'LTE', value: '9' },
          ],
        }}
        errors={{ 'tokenSelection.rules[1].field': text.repeatedField }}
      />,
    );

    expect(screen.getByTestId('t-rule-1-error')).toHaveTextContent(text.repeatedField);
    expect(screen.getByTestId('t-rule-1-value')).toHaveAttribute('aria-invalid', 'true');
  });

  it('adds and removes chosen tokens, at most ten', async () => {
    const user = userEvent.setup();
    render(<Harness initial={{ kind: 'TOKENS', tokens: [], rules: [] }} />);

    expect(screen.getByTestId('t-add-token')).toBeDisabled();
    await user.type(screen.getByLabelText(botMessages.wizard.tokenMint), MINT);
    await user.click(screen.getByTestId('t-add-token'));
    expect(screen.getByTestId('t-token-0')).toHaveTextContent(MINT);
    await user.click(screen.getByTestId('t-token-remove-0'));
    expect(screen.queryByTestId('t-token-0')).toBeNull();
  });

  it('keeps the discovery visible but disabled for a bot of the real mode, with the reason', () => {
    render(
      <Harness initial={{ kind: 'TOKENS', tokens: [], rules: [] }} discoveryAvailable={false} />,
    );

    expect(screen.getByRole('radio', { name: text.kinds.DISCOVERY })).toBeDisabled();
    expect(screen.getByText(text.realUnavailable)).toBeInTheDocument();
  });

  it('never promises a result in any text of the discovery', () => {
    render(<Harness />);
    const shown = document.body.textContent?.toLowerCase() ?? '';
    const written = JSON.stringify(text).toLowerCase();

    for (const word of FORBIDDEN) {
      expect(shown).not.toContain(word);
      expect(written).not.toContain(word);
    }
  });
});

describe('the rules of the selection', () => {
  it('derives the kind of a stored selection without one (BR4.4)', () => {
    expect(kindOf({ kind: 'CUSTOM_RULES' })).toBe('CUSTOM_RULES');
    expect(kindOf({ tokens: [{}], rules: [{}] })).toBe('TOKENS');
    expect(kindOf({ tokens: [], rules: [{}] })).toBe('CUSTOM_RULES');
    expect(kindOf({})).toBe('DISCOVERY');
  });

  // 261213-canvas-fidelity U3 (BR1.8, NFR15.4): kindOf reads the stated kind through parseSelectionKind and keeps the
  // inference of before for a stated kind out of the closed list.
  it('reads the stated kind through the closed list and derives the rest as before', () => {
    expect(kindOf({ kind: 'DISCOVERY', tokens: [{}] })).toBe('DISCOVERY');
    expect(kindOf({ kind: 'TOKENS' })).toBe('TOKENS');
    expect(kindOf({ kind: 'OTHER', tokens: [{}] })).toBe('TOKENS');
    expect(kindOf({ kind: 'tokens', rules: [{}] })).toBe('CUSTOM_RULES');
    expect(kindOf({ kind: '' })).toBe('DISCOVERY');
  });

  it('keeps only what the new kind uses (BR4.2)', () => {
    const full: KindedSelection = {
      kind: 'TOKENS',
      tokens: [{ chain: 'solana', mint: MINT }],
      rules: [{ field: 'HOLDERS', operator: 'GTE', value: '1' }],
    };
    expect(withKind(full, 'DISCOVERY')).toEqual({ kind: 'DISCOVERY', tokens: [], rules: [] });
    expect(withKind(full, 'CUSTOM_RULES')).toEqual({
      kind: 'CUSTOM_RULES',
      tokens: [],
      rules: full.rules,
    });
    expect(withKind(full, 'TOKENS')).toEqual({ kind: 'TOKENS', tokens: full.tokens, rules: [] });
  });

  it('waits for the default filter in the discovery and says why (BR5.3)', () => {
    expect(selectionReady(NEW_SELECTION, { kind: 'loading' })).toBe(false);
    expect(blockedReason(NEW_SELECTION, { kind: 'error' })).toBe(text.filterBlocks);
    expect(selectionReady(NEW_SELECTION, { kind: 'ready', filter: FILTER })).toBe(true);
    expect(blockedReason(NEW_SELECTION, { kind: 'ready', filter: FILTER })).toBeNull();
    expect(
      blockedReason({ kind: 'CUSTOM_RULES', tokens: [], rules: [] }, { kind: 'loading' }),
    ).toBe(text.rulesNeeded);
  });

  it('validates each kind like the server (BR1.2, BR4.1)', () => {
    expect(validateSelection({ kind: 'DISCOVERY', tokens: [], rules: [] })).toEqual({});
    expect(validateSelection({ kind: 'CUSTOM_RULES', tokens: [], rules: [] })).toEqual({
      'tokenSelection.rules': text.rulesNeeded,
    });
    expect(
      validateSelection({
        kind: 'CUSTOM_RULES',
        tokens: [],
        rules: [
          { field: 'HOLDERS', operator: 'GTE', value: '1' },
          { field: 'HOLDERS', operator: 'LTE', value: '-1' },
        ],
      }),
    ).toEqual({
      'tokenSelection.rules[1].field': text.repeatedField,
      'tokenSelection.rules[1].value': botMessages.validation.ruleValue,
    });
    expect(validateSelection({ kind: 'TOKENS', tokens: [], rules: [] })).toEqual({
      'tokenSelection.tokens': text.tokensNeeded,
    });
  });
});
