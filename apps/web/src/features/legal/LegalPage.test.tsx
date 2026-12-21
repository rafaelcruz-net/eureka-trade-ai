import { render, screen } from '@testing-library/react';
import { fakeApi, Providers } from '@/features/auth/test-support';
import { clearLegalCache } from '@/features/legal/legal-api';
import { CURRENT, HISTORY, LEGACY } from '@/features/legal/fixtures';
import { LegalPage, LegalPageView } from '@/features/legal/LegalPage';
import { isLegalPath } from '@/components/DesktopOnlyNotice';

/**
 * Passo 16 / 17 (FR2.1, BR1.14, BR1.15; US2.1, US2.2): the server page of /termos and /privacidade, without a
 * session, with the header, the footer and the error with "Tentar de novo"; only the current version (261221-textos-legais).
 */
function renderView(node: React.ReactElement) {
  return render(<Providers api={fakeApi()}>{node}</Providers>);
}

beforeEach(() => clearLegalCache());

describe('LegalPageView', () => {
  it('a ready page has the skip target, the header with "Entrar", the document and the footer', () => {
    renderView(<LegalPageView kind="privacy" data={{ state: 'ready', document: CURRENT }} />);

    expect(screen.getByRole('main')).toHaveAttribute('id', 'conteudo');
    expect(screen.getByRole('main')).toHaveAccessibleName('Política de privacidade');
    expect(screen.getByTestId('legal-sign-in-link')).toHaveAttribute('href', '/entrar');
    expect(screen.getByTestId('legal-request-button')).toHaveAttribute('href', '/entrar');
    // 261221-textos-legais (decision of the founder): no history of versions on the page.
    expect(screen.queryByTestId('legal-history')).toBeNull();
    expect(screen.getByTestId('site-footer')).toBeInTheDocument();
    expect(screen.queryByTestId('site-footer-accepted-version')).not.toBeInTheDocument();
  });

  // 261210-restyle-v2 U2 (BR5.1): the header of today gains the mark and the "Tema escuro" button, before the h1.
  it('has the "Tema escuro" button and the brand in the header, before the h1', () => {
    renderView(<LegalPageView kind="terms" data={{ state: 'ready', document: CURRENT }} />);

    const toggle = screen.getByRole('button', { name: 'Tema escuro' });
    const header = screen.getByRole('banner');
    expect(header).toContainElement(toggle);
    expect(header).toContainElement(screen.getByTestId('legal-sign-in-link'));
    expect(screen.getByTestId('legal-brand-link')).toHaveAccessibleName('MemeTrade Analytics');
    const heading = screen.getByRole('heading', { level: 1 });
    expect(toggle.compareDocumentPosition(heading) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it.each([
    ['error', { state: 'error' as const }],
    ['ready', { state: 'ready' as const, document: CURRENT }],
  ])('keeps the "Tema escuro" button in the header on a page in %s', (_, data) => {
    renderView(<LegalPageView kind="privacy" data={data} />);

    expect(screen.getByRole('banner')).toContainElement(
      screen.getByRole('button', { name: 'Tema escuro' }),
    );
    expect(screen.getByRole('heading', { level: 1 })).toBeInTheDocument();
  });

  it('a failure shows the error with "Tentar de novo" for the same address', () => {
    renderView(<LegalPageView kind="terms" data={{ state: 'error' }} />);

    expect(screen.getByRole('alert')).toHaveTextContent('Não foi possível carregar o documento');
    expect(screen.getByTestId('legal-retry')).toHaveAttribute('href', '/termos');
    expect(screen.getByRole('main')).toHaveAccessibleName('Não foi possível carregar o documento');
  });

  it('the retry of the current page has no version', () => {
    renderView(<LegalPageView kind="privacy" data={{ state: 'error' }} />);

    expect(screen.getByTestId('legal-retry')).toHaveAttribute('href', '/privacidade');
  });

  // 261221-textos-legais (decision of the founder): only the current version, so no "Versão não encontrada" and no
  // link to another version.
  it('an error offers no "Versão não encontrada" and no link to another version', () => {
    renderView(<LegalPageView kind="privacy" data={{ state: 'error' }} />);

    expect(screen.queryByRole('heading', { name: 'Versão não encontrada' })).toBeNull();
    expect(screen.queryByTestId('legal-current-link')).toBeNull();
  });

  it('a page never shows the old-version banner nor the history, whatever the document', () => {
    renderView(<LegalPageView kind="terms" data={{ state: 'ready', document: LEGACY }} />);

    expect(screen.queryByTestId('legal-old-version-banner')).toBeNull();
    expect(screen.queryByTestId('legal-history')).toBeNull();
  });
});

describe('LegalPage', () => {
  it('reads L1 on the server and renders the document', async () => {
    jest.spyOn(console, 'warn').mockImplementation(() => undefined);
    const fetchImpl = jest.fn(async (input: string | URL | Request) => {
      const url = String(input);
      const body = url.endsWith('/versions') ? HISTORY : CURRENT;
      return { ok: true, status: 200, json: async () => body } as Response;
    }) as unknown as typeof fetch;

    const page = await LegalPage({
      kind: 'terms',
      settings: { origin: 'http://api:8080', fetchImpl },
    });
    renderView(page);

    expect(screen.getByTestId('legal-page-terms')).toBeInTheDocument();
    expect(screen.getByRole('heading', { level: 1, name: 'Termos de uso' })).toBeInTheDocument();
    expect(screen.queryByTestId('legal-version')).toBeNull();
    expect(fetchImpl).toHaveBeenCalledWith(
      'http://api:8080/api/v1/legal/current',
      expect.anything(),
    );
  });

  it('reads only the current version, never the history', async () => {
    const fetchImpl = jest.fn(async () => ({
      ok: true,
      status: 200,
      json: async () => CURRENT,
    })) as unknown as jest.Mock & typeof fetch;

    renderView(
      await LegalPage({ kind: 'privacy', settings: { origin: 'http://api:8080', fetchImpl } }),
    );

    expect(fetchImpl).toHaveBeenCalledTimes(1);
    expect(screen.queryByTestId('legal-history')).toBeNull();
  });

  it('the legal pages never show the desktop-only notice', () => {
    expect(isLegalPath('/termos')).toBe(true);
    expect(isLegalPath('/privacidade')).toBe(true);
    expect(isLegalPath('/privacidade/x')).toBe(true);
    expect(isLegalPath('/conta')).toBe(false);
  });
});
