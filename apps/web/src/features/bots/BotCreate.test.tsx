import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ApiError } from '@/lib/api/client';
import { tokenStore } from '@/lib/auth/token-store';
import type { GuestApi } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { BotCreate } from '@/features/bots/BotCreate';
import { summary, TEMPLATE } from '@/features/bots/fixtures';

const push = jest.fn();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push }),
  useSearchParams: () => new URLSearchParams(),
  useParams: () => ({}),
}));

function renderCreate(api: jest.Mocked<GuestApi>) {
  tokenStore.set('access-token-value');
  render(
    <Providers api={api}>
      <BotCreate timeZone="America/Sao_Paulo" />
    </Providers>,
  );
  return api;
}

function eligibleApi(overrides: Partial<GuestApi> = {}) {
  return fakeApi({
    listStrategyTemplates: jest.fn(async () => [TEMPLATE]),
    getRealEligibility: jest.fn(async () => ({ available: true })),
    ...overrides,
  });
}

async function chooseRealAndConfirm() {
  await userEvent.type(await screen.findByTestId('bot-create-name'), 'Robo real');
  await userEvent.click(screen.getByTestId('mode-REAL'));
  await userEvent.click(screen.getByTestId('bot-create-submit'));
  await userEvent.click(await screen.findByTestId('real-confirm-check'));
  await userEvent.click(screen.getByTestId('real-confirm-create'));
}

beforeEach(() => {
  push.mockReset();
  tokenStore.clear();
});

/**
 * 261121-paper-real-unico U1, Step 18 (US1.1 to US1.3; BR1.1, BR1.5, BR1.7, BR2.3, BR2.7, BR2.8): step 1 of 5, "Modo
 * e nome". Simulado is created at once with the market; Real goes through the confirmation; a domain refusal reads the
 * eligibility again and goes back to Simulado; a technical error keeps the dialog.
 */
describe('BotCreate, step 1 of 5', () => {
  it('reads the eligibility once, starts on Simulado and creates a PAPER draft with the market', async () => {
    const api = renderCreate(
      eligibleApi({ createBot: jest.fn(async () => summary({ state: 'DRAFT' })) }),
    );

    // 261213-canvas-fidelity U3 (BR2.2, BR2.4): step 1 is "Estratégia" and the PAPER button "Criar rascunho".
    expect(screen.getByTestId('bot-create-step')).toHaveTextContent('Etapa 1 de 5: Estratégia');
    expect(await screen.findByTestId('mode-PAPER')).toBeChecked();
    await userEvent.type(screen.getByTestId('bot-create-name'), 'Meu bot');
    expect(screen.getByTestId('bot-create-submit')).toHaveTextContent(/^Criar rascunho$/);
    await userEvent.click(screen.getByTestId('bot-create-submit'));

    expect(api.createBot).toHaveBeenCalledWith({
      templateId: 'MOMENTUM_VOLUME',
      name: 'Meu bot',
      market: 'PAPER',
    });
    expect(api.getRealEligibility).toHaveBeenCalledTimes(1);
    await waitFor(() => expect(push).toHaveBeenCalled());
  });

  it('a REAL bot needs the confirmation and is created with market REAL and the key of the dialog', async () => {
    const api = renderCreate(
      eligibleApi({
        createBot: jest.fn(async () => summary({ state: 'DRAFT', market: 'REAL', mode: 'REAL' })),
      }),
    );

    await chooseRealAndConfirm();

    await waitFor(() => expect(api.createBot).toHaveBeenCalledTimes(1));
    const [body, key] = api.createBot.mock.calls[0] as [unknown, string];
    expect(body).toEqual({ templateId: 'MOMENTUM_VOLUME', name: 'Robo real', market: 'REAL' });
    expect(key).toMatch(/^[0-9a-f-]{36}$/);
    await waitFor(() => expect(push).toHaveBeenCalled());
  });

  it('choosing Real changes the button to the confirmation and sends nothing before it', async () => {
    const api = renderCreate(eligibleApi());

    await userEvent.type(await screen.findByTestId('bot-create-name'), 'Robo');
    await userEvent.click(screen.getByTestId('mode-REAL'));
    expect(screen.getByTestId('bot-create-submit')).toHaveTextContent(
      'Continuar para a confirmação',
    );
    await userEvent.click(screen.getByTestId('bot-create-submit'));

    expect(await screen.findByTestId('real-confirm')).toBeInTheDocument();
    expect(api.createBot).not.toHaveBeenCalled();
  });

  it('a domain refusal reads the eligibility again, goes back to Simulado and says why with the code', async () => {
    const getRealEligibility = jest
      .fn()
      .mockResolvedValueOnce({ available: true })
      .mockResolvedValueOnce({ available: false, reason: 'KILL_SWITCH' });
    renderCreate(
      eligibleApi({
        getRealEligibility,
        createBot: jest.fn(async () => {
          throw new ApiError(409, 'REAL_NOT_ELIGIBLE', 'KILL_SWITCH', 'corr-409');
        }),
      }),
    );

    await chooseRealAndConfirm();

    const refusal = await screen.findByTestId('bot-create-refused');
    expect(refusal).toHaveTextContent('O bot real não foi criado.');
    expect(refusal).toHaveTextContent(
      'As operações reais estão suspensas pelo sistema no momento.',
    );
    expect(refusal).toHaveTextContent('corr-409');
    await waitFor(() => expect(refusal).toHaveFocus());
    expect(screen.getByTestId('mode-PAPER')).toBeChecked();
    expect(screen.queryByTestId('real-confirm')).toBeNull();
    expect(screen.getByTestId('bot-create-name')).toHaveValue('Robo real');
    expect(getRealEligibility).toHaveBeenCalledTimes(2);
  });

  it('a technical error keeps the dialog open with "Tentar de novo"', async () => {
    renderCreate(
      eligibleApi({
        createBot: jest.fn(async () => {
          throw new ApiError(503, 'SERVICE_UNAVAILABLE', undefined, 'corr-503');
        }),
      }),
    );

    await chooseRealAndConfirm();

    expect(await screen.findByTestId('real-confirm-error')).toHaveTextContent('corr-503');
    expect(screen.getByTestId('real-confirm')).toBeInTheDocument();
  });

  it('a failed eligibility leaves Real in error with a retry, and Simulado still creates', async () => {
    const getRealEligibility = jest
      .fn()
      .mockRejectedValueOnce(new ApiError(503, 'SERVICE_UNAVAILABLE', undefined, 'corr-1'))
      .mockResolvedValueOnce({ available: false, reason: 'NOT_RELEASED' });
    renderCreate(eligibleApi({ getRealEligibility }));

    expect(await screen.findByTestId('mode-REAL-error')).toHaveTextContent('corr-1');
    await userEvent.click(screen.getByTestId('mode-REAL-retry'));

    expect(await screen.findByTestId('mode-REAL-reason')).toHaveTextContent(
      'Sua conta ainda não foi liberada para o modo real.',
    );
    expect(screen.getByTestId('mode-PAPER')).toBeChecked();
  });

  // 261213-canvas-fidelity U3 (BR2.3, BR2.4): the first focus is the radio "Simulado"; the groups in the order of the
  // canvas, each a fieldset with its legend, and "Voltar" back to the list.
  it('focuses "Simulado" and shows the groups in the order of the canvas, with "Voltar" to the list', async () => {
    renderCreate(eligibleApi());

    await screen.findByTestId('bot-create-MOMENTUM_VOLUME');
    expect(screen.getByTestId('mode-PAPER')).toHaveFocus();
    expect(screen.getByTestId('bot-create-title')).not.toHaveFocus();
    const legends = Array.from(document.querySelectorAll('form legend')).map((legend) =>
      legend.textContent?.trim(),
    );
    expect(legends).toEqual(['Modo do bot', 'Estratégia modelo', 'Como o bot escolhe os tokens']);
    expect(screen.getByTestId('bot-create-back')).toHaveAttribute('href', '/bots');
    expect(screen.getByRole('list', { name: 'Etapas' })).toBeInTheDocument();
    expect(screen.getByTestId('bot-create-name')).toHaveAccessibleDescription(
      'De 1 a 60 caracteres.',
    );
  });

  // 261213-canvas-fidelity U3 (BR2.5, BR2.6): without a mint the kind starts in the discovery and goes to the address.
  it('starts the kind in "Descoberta automática" and opens the wizard with it in the address', async () => {
    renderCreate(eligibleApi({ createBot: jest.fn(async () => summary({ state: 'DRAFT' })) }));

    expect(await screen.findByTestId('bot-create-kind-DISCOVERY')).toBeChecked();
    await userEvent.click(screen.getByTestId('bot-create-kind-CUSTOM_RULES'));
    await userEvent.type(screen.getByTestId('bot-create-name'), 'Meu bot');
    await userEvent.click(screen.getByTestId('bot-create-submit'));

    await waitFor(() => expect(push).toHaveBeenCalled());
    const address = new URL(push.mock.calls[0]?.[0] as string, 'https://app.test');
    expect(address.searchParams.get('kind')).toBe('CUSTOM_RULES');
    expect(window.localStorage.length).toBe(0);
    expect(window.sessionStorage.length).toBe(0);
  });

  it('refuses a name of 61 characters after trimming and creates nothing', async () => {
    const api = renderCreate(eligibleApi());

    // The field has maxLength 60; without it (an old browser, a paste by script) the screen still refuses 61.
    const name = await screen.findByTestId('bot-create-name');
    name.removeAttribute('maxlength');
    // 261216-web-canvas-fidelity U3: pasted, not typed key by key; 61 key strokes passed the 5 s of Jest under the
    // coverage run of the whole suite (the same refusal is checked).
    await userEvent.click(name);
    await userEvent.paste('b'.repeat(61));
    await userEvent.click(screen.getByTestId('bot-create-submit'));

    expect(screen.getByTestId('bot-create-error')).toHaveTextContent(
      'Informe um nome de 1 a 60 caracteres.',
    );
    expect(api.createBot).not.toHaveBeenCalled();
  });

  it('refuses an empty name before anything is sent, in either mode', async () => {
    const api = renderCreate(eligibleApi());

    await userEvent.click(await screen.findByTestId('mode-REAL'));
    await userEvent.click(screen.getByTestId('bot-create-submit'));

    expect(screen.getByTestId('bot-create-error')).toHaveTextContent('Informe um nome');
    expect(screen.queryByTestId('real-confirm')).toBeNull();
    expect(api.createBot).not.toHaveBeenCalled();
  });
});
