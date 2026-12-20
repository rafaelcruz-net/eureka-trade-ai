import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { SiteFooter } from '@/components/shell/SiteFooter';

/**
 * Passo 17 (FR2.2, BR1.11; AC2.2.1): the legal footer has the two legal links in a labelled navigation.
 *
 * 261216-web-canvas-fidelity, manual validation of the founder (2026-12-20; board WebTermos; adjusted test): the
 * footer of the board, only on the public legal pages: the brand first, then "Termos de uso" and "Política de
 * privacidade"; the accepted version left the footer (the account screen shows it with the terms).
 */
describe('SiteFooter', () => {
  it('has the links to "Termos de uso" and "Política de privacidade" in a labelled navigation', () => {
    render(<SiteFooter />);

    expect(screen.getByRole('navigation', { name: 'Documentos legais' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Termos de uso' })).toHaveAttribute('href', '/termos');
    expect(screen.getByRole('link', { name: 'Política de privacidade' })).toHaveAttribute(
      'href',
      '/privacidade',
    );
  });

  it('is the footer of the board: a <footer>, the brand first, in the muted color with a line above', () => {
    render(<SiteFooter />);

    const footer = screen.getByRole('contentinfo');
    expect(footer.tagName).toBe('FOOTER');
    expect(footer.firstElementChild).toBe(screen.getByTestId('site-footer-brand'));
    expect(screen.getByTestId('site-footer-brand')).toHaveTextContent('MemeTrade Analytics');
    expect(footer).toHaveClass('border-t', 'bg-card', 'gap-5', 'py-5', 'md:px-8', 'text-sm');
    expect(footer).toHaveClass('text-muted-foreground');
    expect(screen.getByTestId('site-footer-terms-link')).toHaveClass('text-link');
    expect(footer.querySelectorAll('[style]')).toHaveLength(0);
  });

  it('never shows an accepted version', () => {
    render(<SiteFooter />);

    expect(screen.getByRole('contentinfo')).not.toHaveTextContent('Versão aceita');
    expect(screen.queryByTestId('site-footer-accepted-version')).toBeNull();
  });

  it('the links are reachable by keyboard in order', async () => {
    render(<SiteFooter />);

    await userEvent.tab();
    expect(screen.getByTestId('site-footer-terms-link')).toHaveFocus();
    await userEvent.tab();
    expect(screen.getByTestId('site-footer-privacy-link')).toHaveFocus();
  });
});
