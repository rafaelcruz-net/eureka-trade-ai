import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { DefaultFilterPage } from '@/features/default-filter/DefaultFilterPage';
import { AdminShell } from '@/features/layout/AdminShell';
import type { DefaultFilterHistory, DefaultFilterVersion } from '@/lib/api/admin-api';
import { tokenStore } from '@/lib/auth/token-store';
import { ApiError } from '@/lib/api/client';
import { messages } from '@/lib/i18n/messages';
import { Providers, fakeAdminApi, screenCalls } from '@/test-support';

const text = messages.defaultFilter;

function version(
  number: number,
  values: [string, string, string, string, string],
  createdBy = 'migration',
): DefaultFilterVersion {
  return {
    version: number,
    riskWeightSetVersion: 1,
    createdBy,
    createdAt: '2026-12-02T00:00:00Z',
    rules: [
      { field: 'LIQUIDITY', operator: 'GTE', value: values[0] },
      { field: 'VOLUME_24H', operator: 'GTE', value: values[1] },
      { field: 'HOLDERS', operator: 'GTE', value: values[2] },
      { field: 'AGE_MINUTES', operator: 'GTE', value: values[3] },
      { field: 'RISK_SCORE', operator: 'LTE', value: values[4] },
    ],
  };
}

const V1 = version(1, ['50000', '100000', '200', '60', '69']);
const V2 = version(
  2,
  ['60000', '100000', '200', '60', '69'],
  '0f9c2b7e-1111-4222-8333-444455556666',
);

const HISTORY: DefaultFilterHistory = {
  current: 1,
  riskBandLimit: { weightSetVersion: 1, mediumMax: 69 },
  versions: [V1],
};

const HISTORY_2: DefaultFilterHistory = { ...HISTORY, current: 2, versions: [V2, V1] };

/** 261213-canvas-fidelity U5 (BR6.2): the accessible name of each field, the label with its operator. */
const LABELS = {
  LIQUIDITY: 'Liquidez mínima (US$) (pelo menos)',
  VOLUME_24H: 'Volume mínimo em 24 h (US$) (pelo menos)',
  HOLDERS: 'Holders mínimos (pelo menos)',
  AGE_MINUTES: 'Idade mínima (minutos) (pelo menos)',
  RISK_SCORE: 'Risco máximo (0 a 100) (no máximo)',
} as const;

function renderPage(
  api = fakeAdminApi({ listDefaultFilterVersions: jest.fn(async () => HISTORY) }),
) {
  render(
    <Providers api={api}>
      <AdminShell title={messages.defaultFilter.title} titleId="default-filter-title">
        <DefaultFilterPage timeZone="UTC" />
      </AdminShell>
    </Providers>,
  );
  return api;
}

async function type(field: string, value: string) {
  const input = await screen.findByTestId(`default-filter-input-${field}`);
  await userEvent.clear(input);
  await userEvent.type(input, value);
}

function problem(status: number, code: string, body: Record<string, unknown>): ApiError {
  return new ApiError(status, code, undefined, [], undefined, undefined, 'c-1', { code, ...body });
}

describe('default filter screen M9 (BR6.1 to BR6.3, BR6.5)', () => {
  beforeEach(() => tokenStore.clear());

  it('shows the loading, error with retry and empty states as distinct states', async () => {
    let failFirst: (failure: unknown) => void = () => undefined;
    const first = new Promise<DefaultFilterHistory>((_resolve, reject) => {
      failFirst = reject;
    });
    const api = renderPage(
      fakeAdminApi({
        listDefaultFilterVersions: jest
          .fn()
          .mockReturnValueOnce(first)
          .mockResolvedValueOnce({ ...HISTORY, versions: [] }),
      }),
    );

    expect(await screen.findByTestId('default-filter-loading')).toHaveTextContent(text.loading);
    failFirst(new ApiError(503, 'SERVICE_UNAVAILABLE'));
    expect(await screen.findByTestId('default-filter-error')).toHaveTextContent(text.error);
    await userEvent.click(screen.getByTestId('default-filter-retry'));
    expect(await screen.findByTestId('default-filter-empty')).toHaveTextContent(text.empty);
    expect(api.listDefaultFilterVersions).toHaveBeenCalledTimes(2);
  });

  it('shows the minimum below each field before sending and sends nothing', async () => {
    const api = renderPage();
    await type('LIQUIDITY', '9999.99');
    await type('HOLDERS', '49.5');
    await type('RISK_SCORE', '70');

    await userEvent.click(screen.getByTestId('default-filter-save'));

    expect(screen.getByTestId('default-filter-error-LIQUIDITY')).toHaveTextContent(
      text.belowMinimum('10000'),
    );
    expect(screen.getByTestId('default-filter-error-HOLDERS')).toHaveTextContent(text.wholeNumber);
    expect(screen.getByTestId('default-filter-error-RISK_SCORE')).toHaveTextContent(
      text.aboveMaximum('69'),
    );
    expect(screen.getByTestId('default-filter-input-LIQUIDITY')).toHaveAttribute(
      'aria-invalid',
      'true',
    );
    expect(api.createDefaultFilterVersion).not.toHaveBeenCalled();
  });

  it('saves a tighter version without the dialog, with a new key, and shows the new history', async () => {
    let created = false;
    const api = renderPage(
      fakeAdminApi({
        listDefaultFilterVersions: jest.fn(async () => (created ? HISTORY_2 : HISTORY)),
        createDefaultFilterVersion: jest.fn(async () => {
          created = true;
          return V2;
        }),
      }),
    );
    await type('LIQUIDITY', '60000');

    await userEvent.click(screen.getByTestId('default-filter-save'));

    expect(await screen.findByTestId('default-filter-message')).toHaveTextContent(text.created(2));
    expect(api.getAffectedBots).not.toHaveBeenCalled();
    expect(screen.queryByTestId('default-filter-dialog')).toBeNull();
    expect(api.createDefaultFilterVersion).toHaveBeenCalledWith(
      {
        baseVersion: 1,
        rules: [
          { field: 'LIQUIDITY', operator: 'GTE', value: '60000' },
          { field: 'VOLUME_24H', operator: 'GTE', value: '100000' },
          { field: 'HOLDERS', operator: 'GTE', value: '200' },
          { field: 'AGE_MINUTES', operator: 'GTE', value: '60' },
          { field: 'RISK_SCORE', operator: 'LTE', value: '69' },
        ],
      },
      'key-1',
    );
    expect(await screen.findByTestId('default-filter-history-row-2')).toHaveTextContent('0f9c2b7e');
    expect(screen.getByTestId('default-filter-history-row-2')).toHaveTextContent('50000 → 60000');
  });

  it('opens the dialog with the PAPER and REAL counts on separate lines and no total when it loosens', async () => {
    const api = renderPage(
      fakeAdminApi({
        listDefaultFilterVersions: jest.fn(async () => HISTORY),
        getAffectedBots: jest.fn(async () => ({ paper: 12, real: 3 })),
        createDefaultFilterVersion: jest.fn(async () => V2),
      }),
    );
    await type('LIQUIDITY', '40000');
    await type('HOLDERS', '900');

    await userEvent.click(screen.getByTestId('default-filter-save'));

    const dialog = await screen.findByTestId('default-filter-dialog');
    expect(within(dialog).getByTestId('default-filter-dialog-paper')).toHaveTextContent(
      text.dialog.paper('12'),
    );
    expect(within(dialog).getByTestId('default-filter-dialog-real')).toHaveTextContent(
      text.dialog.real('3'),
    );
    expect(dialog).not.toHaveTextContent('15');
    expect(api.createDefaultFilterVersion).not.toHaveBeenCalled();
    await userEvent.click(within(dialog).getByTestId('default-filter-dialog-confirm'));
    await waitFor(() =>
      expect(api.createDefaultFilterVersion).toHaveBeenCalledWith(
        expect.objectContaining({ confirmedAffected: { paper: 12, real: 3 } }),
        'key-1',
      ),
    );
  });

  it('reopens the dialog with the new numbers after AFFECTED_COUNT_CHANGED and sends a new key', async () => {
    const create = jest
      .fn()
      .mockRejectedValueOnce(
        problem(409, 'AFFECTED_COUNT_CHANGED', { affected: { paper: 13, real: 4 } }),
      )
      .mockResolvedValueOnce(V2);
    const api = renderPage(
      fakeAdminApi({
        listDefaultFilterVersions: jest.fn(async () => HISTORY),
        getAffectedBots: jest.fn(async () => ({ paper: 12, real: 3 })),
        createDefaultFilterVersion: create,
      }),
    );
    await type('LIQUIDITY', '40000');
    await userEvent.click(screen.getByTestId('default-filter-save'));
    await userEvent.click(await screen.findByTestId('default-filter-dialog-confirm'));

    expect(await screen.findByTestId('default-filter-dialog-changed')).toHaveTextContent(
      text.dialog.changed,
    );
    expect(screen.getByTestId('default-filter-dialog-paper')).toHaveTextContent(
      text.dialog.paper('13'),
    );
    expect(screen.getByTestId('default-filter-dialog-real')).toHaveTextContent(
      text.dialog.real('4'),
    );
    await userEvent.click(screen.getByTestId('default-filter-dialog-confirm'));

    await waitFor(() => expect(create).toHaveBeenCalledTimes(2));
    expect(create.mock.calls[0][1]).toBe('key-1');
    expect(create.mock.calls[1][1]).toBe('key-2');
    expect(create.mock.calls[1][0]).toEqual(
      expect.objectContaining({ confirmedAffected: { paper: 13, real: 4 } }),
    );
    expect(api.getAffectedBots).toHaveBeenCalledTimes(1);
  });

  it('reloads the version in force on a conflict and keeps what was typed', async () => {
    let conflicted = false;
    const create = jest
      .fn()
      .mockImplementationOnce(async () => {
        conflicted = true;
        throw problem(409, 'FILTER_VERSION_CONFLICT', { currentVersion: 2 });
      })
      .mockResolvedValueOnce(version(3, ['70000', '100000', '200', '60', '69']));
    renderPage(
      fakeAdminApi({
        listDefaultFilterVersions: jest.fn(async () => (conflicted ? HISTORY_2 : HISTORY)),
        createDefaultFilterVersion: create,
      }),
    );
    await type('LIQUIDITY', '70000');

    await userEvent.click(screen.getByTestId('default-filter-save'));

    expect(await screen.findByTestId('default-filter-message')).toHaveTextContent(text.conflict);
    expect(await screen.findByText(text.currentTitle(2))).toBeInTheDocument();
    expect(screen.getByTestId('default-filter-input-LIQUIDITY')).toHaveValue('70000');
    await userEvent.click(screen.getByTestId('default-filter-save'));
    await waitFor(() => expect(create).toHaveBeenCalledTimes(2));
    expect(create.mock.calls[1][0]).toEqual(expect.objectContaining({ baseVersion: 2 }));
  });

  it('has a heading, a visible label on every field, a named history region and a dialog closed by Esc', async () => {
    renderPage(
      fakeAdminApi({
        listDefaultFilterVersions: jest.fn(async () => HISTORY),
        getAffectedBots: jest.fn(async () => ({ paper: 1, real: 0 })),
      }),
    );

    expect(await screen.findByRole('heading', { level: 1, name: text.title })).toBeInTheDocument();
    // 261213-canvas-fidelity U5 (BR6.2; BR12.1 table): the visible label has the operator in brackets.
    for (const label of Object.values(LABELS)) {
      expect(await screen.findByLabelText(label)).toBeInTheDocument();
    }
    expect(screen.getByRole('region', { name: text.historyRegion })).toHaveAttribute(
      'tabindex',
      '0',
    );
    await type('RISK_SCORE', '60');
    await type('AGE_MINUTES', '10');
    await userEvent.click(screen.getByTestId('default-filter-save'));
    expect(await screen.findByRole('dialog')).toBeInTheDocument();
    await userEvent.keyboard('{Escape}');
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  // 261206-frontend-redesign U4 (BR4.11; AC4.2.2): the floor of each field is help text linked by aria-describedby; an
  // error comes after it, in the same description.
  it('links the floor of each field as its help text, and the error after it', async () => {
    renderPage(fakeAdminApi({ listDefaultFilterVersions: jest.fn(async () => HISTORY) }));

    // 261213-canvas-fidelity U5 (BR6.2; BR12.1 table): found by the label with the operator.
    const liquidity = await screen.findByLabelText(LABELS.LIQUIDITY);
    expect(liquidity).toHaveAttribute('aria-describedby', 'default-filter-help-LIQUIDITY');
    expect(liquidity).toHaveAccessibleDescription(text.floor('10000'));
    expect(screen.getByLabelText(LABELS.HOLDERS)).toHaveAccessibleDescription(text.floor('50'));
    expect(screen.getByTestId('default-filter-help-RISK_SCORE')).toHaveTextContent(
      text.ceiling(String(HISTORY.riskBandLimit.mediumMax)),
    );

    await type('LIQUIDITY', '9999');
    await userEvent.click(screen.getByTestId('default-filter-save'));

    expect(screen.getByLabelText(LABELS.LIQUIDITY)).toHaveAttribute(
      'aria-describedby',
      'default-filter-help-LIQUIDITY default-filter-error-LIQUIDITY',
    );
    expect(screen.getByLabelText(LABELS.LIQUIDITY)).toHaveAccessibleDescription(
      `${text.floor('10000')} ${text.belowMinimum('10000')}`,
    );
  });

  it('says every state in text: the version in force, the fixed note and the server refusals', async () => {
    renderPage(
      fakeAdminApi({
        listDefaultFilterVersions: jest.fn(async () => HISTORY_2),
        createDefaultFilterVersion: jest
          .fn()
          .mockRejectedValueOnce(problem(422, 'FILTER_UNCHANGED', {}))
          .mockRejectedValueOnce(
            problem(422, 'FILTER_BELOW_MINIMUM', {
              violations: [{ field: 'VOLUME_24H', problem: 'BELOW_MINIMUM', minimum: '10000' }],
            }),
          )
          .mockRejectedValueOnce(new ApiError(503, 'RISK_WEIGHTS_UNAVAILABLE')),
      }),
    );

    // 261213-canvas-fidelity U5 (Q8 C; BR6.1, BR6.3; NFR1.5; BR12.1 table): the fixed note and the card leave; the
    // version in force is "Versão vigente: N" beside "Nova versão", its value in the field and "vigente" in a badge.
    const row = await screen.findByTestId('default-filter-history-row-2');
    expect(row).toHaveTextContent(`2${text.current}`);
    expect(within(row).getByText(text.current)).toHaveAttribute('data-slot', 'badge');
    expect(screen.queryByTestId('default-filter-next-cycle')).toBeNull();
    expect(screen.queryByTestId('default-filter-current-LIQUIDITY')).toBeNull();
    expect(screen.getByTestId('default-filter-current')).toHaveTextContent(text.currentTitle(2));
    expect(screen.getByTestId('default-filter-input-LIQUIDITY')).toHaveValue('60000');
    expect(row).toHaveTextContent('60000');
    await userEvent.click(screen.getByTestId('default-filter-save'));
    expect(await screen.findByTestId('default-filter-message')).toHaveTextContent(text.unchanged);
    await userEvent.click(screen.getByTestId('default-filter-save'));
    expect(await screen.findByTestId('default-filter-error-VOLUME_24H')).toHaveTextContent(
      text.belowMinimum('10000'),
    );
    await userEvent.click(screen.getByTestId('default-filter-save'));
    expect(await screen.findByText(text.unavailable)).toBeInTheDocument();
  });

  // 261213-canvas-fidelity U5 (Q8 C; BR6.1 to BR6.4; NFR10.4, NFR13.2, NFR15.6, NFR15.8).
  it('says the next cycle inside the loosening dialog', async () => {
    renderPage(
      fakeAdminApi({
        listDefaultFilterVersions: jest.fn(async () => HISTORY),
        getAffectedBots: jest.fn(async () => ({ paper: 1, real: 2 })),
      }),
    );
    await type('RISK_SCORE', '60');
    await type('AGE_MINUTES', '10');
    await userEvent.click(screen.getByTestId('default-filter-save'));

    expect(await screen.findByTestId('default-filter-dialog')).toHaveTextContent(text.nextCycle);
  });

  it('reads only the versions on opening, and a tighter version never asks for the affected bots', async () => {
    const api = renderPage(
      fakeAdminApi({
        listDefaultFilterVersions: jest.fn(async () => HISTORY),
        createDefaultFilterVersion: jest.fn(async () => V2),
      }),
    );
    await screen.findByTestId('default-filter-form');
    await waitFor(() => expect(api.getKillSwitch).toHaveBeenCalled());
    expect(screenCalls(api, { inShell: true })).toEqual(['listDefaultFilterVersions']);
    expect(api.listDefaultFilterVersions).toHaveBeenCalledTimes(1);

    await type('LIQUIDITY', '60000');
    await userEvent.click(screen.getByTestId('default-filter-save'));

    await waitFor(() => expect(api.createDefaultFilterVersion).toHaveBeenCalledTimes(1));
    expect(api.getAffectedBots).not.toHaveBeenCalled();
  });

  it('puts "Versão vigente: N" beside "Nova versão", the history below the form, and no style attribute', async () => {
    renderPage();
    const form = await screen.findByTestId('default-filter-form');

    expect(
      within(form).getByRole('heading', { level: 2, name: text.formTitle }),
    ).toBeInTheDocument();
    expect(within(form).getByTestId('default-filter-current')).toHaveTextContent(
      text.currentTitle(1),
    );
    const history = screen.getByRole('region', { name: text.historyRegion });
    expect(form.compareDocumentPosition(history) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    expect(screen.getByTestId('default-filter-page').querySelectorAll('[style]')).toHaveLength(0);
  });
});
