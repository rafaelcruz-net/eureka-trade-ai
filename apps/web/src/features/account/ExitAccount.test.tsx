import { act, render, screen, within } from '@testing-library/react';
import { ApiError } from '@/lib/api/client';
import type { GuestApi } from '@/lib/api/guest-api';
import { tokenStore } from '@/lib/auth/token-store';
import { ExitAccount } from '@/features/account/ExitAccount';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { SaleToSignProvider } from '@/features/real/exits/SaleToSignProvider';

/** 261229-cadastro-usuario U5, Step 11, written right after the screen (F6 item 7; US3.2; NFR5.3): screen 22. */
jest.mock('next/navigation', () => ({
  useRouter: () => ({ replace: jest.fn(), push: jest.fn() }),
  useSearchParams: () => new URLSearchParams(),
  usePathname: () => '/conta',
}));

async function mount(overrides: Partial<GuestApi> = {}) {
  const api = fakeApi({
    getAccountStanding: jest.fn(async () => ({
      state: 'REGISTRATION_PENDING' as const,
      refusalReason: null,
    })),
    getBotWallet: jest.fn(async () => {
      throw new ApiError(404, 'NOT_FOUND');
    }),
    listDataRequests: jest.fn(async () => []),
    ...overrides,
  });
  render(
    <Providers api={api} readStanding>
      <SaleToSignProvider>
        <ExitAccount timeZone="UTC" />
      </SaleToSignProvider>
    </Providers>,
  );
  await act(async () => void (await new Promise((done) => setTimeout(done, 20))));
  return api;
}

beforeEach(() => tokenStore.set('token-1'));
afterEach(() => tokenStore.clear());

describe('ExitAccount', () => {
  it('shows the requests and never reads the data of the account', async () => {
    const api = await mount();

    expect(screen.getByRole('heading', { level: 1, name: 'Conta' })).toHaveFocus();
    expect(screen.getByTestId('data-requests-section')).toBeInTheDocument();
    expect(api.listDataRequests).toHaveBeenCalledTimes(1);
    expect(api.getAccount).not.toHaveBeenCalled();
    expect(screen.queryByTestId('exit-only-notice')).toBeNull();
  });

  it('links the two documents', async () => {
    await mount();

    const card = screen.getByRole('region', { name: 'Documentos' });
    expect(
      within(card)
        .getAllByRole('link')
        .map((link) => [link.textContent, link.getAttribute('href')]),
    ).toEqual([
      ['Termos de uso', '/termos'],
      ['Política de privacidade', '/privacidade'],
    ]);
  });

  it('keeps the form and the documents when the list of requests fails', async () => {
    await mount({
      listDataRequests: jest.fn(async () => {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      }),
    });

    expect(screen.getByTestId('data-requests-error')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Fazer um pedido' })).toBeEnabled();
    expect(screen.getByTestId('exit-documents')).toBeInTheDocument();
  });
});
