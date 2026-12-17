import { render, screen } from '@testing-library/react';
import userEvent, { type UserEvent } from '@testing-library/user-event';
import { tokenStore } from '@/lib/auth/token-store';
import type { GuestApi } from '@/lib/api/guest-api';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { BotCreate } from '@/features/bots/BotCreate';
import { BotWizard } from '@/features/bots/BotWizard';
import { detail, LIMITS, summary, TEMPLATE } from '@/features/bots/fixtures';

/**
 * 261206-frontend-redesign U2 (W5, W6; BR2.2, BR2.11; AC2.1.2): each step of the creation sits in a Card whose h2 is
 * the progress in text of today ("Etapa N de 5: ..."); moving forward or back puts the focus on that h2; the first step
 * shown keeps the first focus on the h1; the radios stay native.
 */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  useParams: () => ({ botId: '0b0e0000-0000-4000-8000-000000000001' }),
}));

let user: UserEvent;

beforeEach(() => {
  tokenStore.clear();
  user = userEvent.setup({ delay: null });
});

function renderWizard(draftStep: number, overrides: Partial<GuestApi> = {}) {
  const api = fakeApi({
    getBot: jest.fn(async () =>
      detail({
        draftStep,
        limits: LIMITS,
        virtualBalance: '1000.000000',
        tokenSelection: {
          kind: 'CUSTOM_RULES',
          tokens: [],
          rules: [{ field: 'HOLDERS', operator: 'GTE', value: '1' }],
        } as never,
      }),
    ),
    listStrategyTemplates: jest.fn(async () => [TEMPLATE]),
    saveBotDraft: jest.fn(async () => summary({ state: 'DRAFT' })),
    ...overrides,
  });
  tokenStore.set('access-token-value');
  render(
    <Providers api={api}>
      <BotWizard />
    </Providers>,
  );
  return api;
}

// 261213-canvas-fidelity U3 (BR2.1 to BR2.3, BR2.10, BR3.1): the h2 of the progress is only for screen readers and a
// change of step puts the focus on the first field of the new step (on the review, its h3).
describe('the steps of the wizard (W6)', () => {
  it('step 2 opens with its progress as the h2 of the step card, the focus staying on the h1', async () => {
    renderWizard(1);

    const step = await screen.findByRole('heading', {
      level: 2,
      name: 'Etapa 2 de 5: Seleção de tokens',
    });
    expect(step).toHaveAttribute('data-testid', 'wizard-step');
    expect(step).toHaveAttribute('tabindex', '-1');
    expect(step).toHaveClass('sr-only');
    expect(step.closest('[data-slot="canvas-card"]')).toContainElement(
      screen.getByTestId('wizard-step-1'),
    );
    expect(screen.getByTestId('wizard-title')).toHaveFocus();
    expect(
      screen.getByRole('list', { name: 'Etapas' }).querySelector('[aria-current="step"]'),
    ).toHaveTextContent('Seleção de tokens');
  });

  it('"Continuar" moves to "Etapa 3 de 5" and puts the focus on its first field', async () => {
    renderWizard(1);

    await user.click(await screen.findByTestId('wizard-next-1'));

    expect(
      await screen.findByRole('heading', { level: 2, name: 'Etapa 3 de 5: Saldo virtual' }),
    ).toBeInTheDocument();
    expect(screen.getByTestId('wizard-balance')).toHaveFocus();
    expect(screen.getByTestId('wizard-step-2')).toBeInTheDocument();
  });

  it('"Voltar" moves back to "Etapa 2 de 5" and puts the focus on its first field, sending nothing', async () => {
    const api = renderWizard(2);

    await user.click(await screen.findByTestId('wizard-back-2'));

    expect(
      await screen.findByRole('heading', { level: 2, name: 'Etapa 2 de 5: Seleção de tokens' }),
    ).toBeInTheDocument();
    expect(screen.getByTestId('wizard-kind-CUSTOM_RULES')).toHaveFocus();
    expect(api.saveBotDraft).not.toHaveBeenCalled();
  });

  it('the review is "Etapa 5 de 5" and holds the start', async () => {
    renderWizard(3);

    expect(await screen.findByTestId('wizard-step')).toHaveTextContent('Etapa 4 de 5: Limites');
    await user.click(screen.getByTestId('wizard-next-3'));
    expect(
      await screen.findByRole('heading', { level: 2, name: 'Etapa 5 de 5: Revisão' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 3, name: 'Revisão' })).toHaveFocus();
    expect(screen.getByTestId('wizard-start')).toHaveTextContent('Iniciar bot PAPER');
  });

  it('a REAL bot keeps the review as "Etapa 4 de 5" and the start as "Etapa 5 de 5: Início"', async () => {
    renderWizard(3, {
      getBot: jest.fn(async () =>
        detail({
          market: 'REAL',
          mode: 'REAL',
          draftStep: 3,
          tokenSelection: {
            kind: 'CUSTOM_RULES',
            tokens: [],
            rules: [{ field: 'HOLDERS', operator: 'GTE', value: '1' }],
          } as never,
        }),
      ),
    });

    expect(await screen.findByTestId('wizard-step')).toHaveTextContent('Etapa 4 de 5: Revisão');
    expect(screen.getByRole('list', { name: 'Etapas' })).toHaveTextContent('Limites REAL da conta');
    await user.click(screen.getByTestId('wizard-next-3'));
    expect(
      await screen.findByRole('heading', { level: 2, name: 'Etapa 5 de 5: Início' }),
    ).toBeInTheDocument();
    expect(screen.getByTestId('wizard-start')).toHaveFocus();
  });

  it('the limits keep their error next to the field, linked and marked invalid', async () => {
    renderWizard(2);

    const balance = await screen.findByTestId('wizard-balance');
    await user.clear(balance);
    await user.type(balance, 'abc');
    await user.click(screen.getByTestId('wizard-next-2'));

    const error = await screen.findByTestId('wizard-balance-error');
    expect(balance).toHaveAttribute('aria-invalid', 'true');
    expect(balance.getAttribute('aria-describedby')).toContain(error.id);
  });
});

describe('the first step of the creation (W5)', () => {
  function renderCreate() {
    tokenStore.set('access-token-value');
    render(
      <Providers
        api={fakeApi({
          listStrategyTemplates: jest.fn(async () => [TEMPLATE]),
          getRealEligibility: jest.fn(async () => ({ available: true })),
        })}
      >
        <BotCreate timeZone="America/Sao_Paulo" />
      </Providers>,
    );
  }

  it('shows "Etapa 1 de 5: Estratégia" as the h2 of the card, the radios native', async () => {
    renderCreate();

    const step = screen.getByRole('heading', { level: 2, name: 'Etapa 1 de 5: Estratégia' });
    expect(step).toHaveClass('sr-only');
    expect(step).toHaveAttribute('data-testid', 'bot-create-step');
    expect(step.closest('[data-slot="canvas-card"]')).toContainElement(
      screen.getByTestId('bot-create-form'),
    );
    const paper = screen.getByTestId('mode-PAPER');
    expect(paper.tagName).toBe('INPUT');
    expect(paper).toHaveAttribute('type', 'radio');
    expect(await screen.findByTestId('bot-create-MOMENTUM_VOLUME')).toHaveAttribute(
      'type',
      'radio',
    );
  });

  it('a missing name shows the error next to the field, linked and marked invalid', async () => {
    renderCreate();

    await user.click(await screen.findByTestId('bot-create-submit'));

    const error = await screen.findByTestId('bot-create-error');
    const name = screen.getByTestId('bot-create-name');
    expect(name).toHaveAttribute('aria-invalid', 'true');
    expect(name.getAttribute('aria-describedby')).toContain(error.id);
  });
});
