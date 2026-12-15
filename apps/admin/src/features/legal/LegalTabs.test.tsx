import { render, screen, within } from '@testing-library/react';
import { LegalTabs } from '@/features/legal/LegalTabs';

/**
 * 261213-canvas-fidelity U5 (BR11.2; NFR12.4): the navigation between the two public documents. The test labels in the
 * properties prove it has no text of its own.
 */
const TITLES = { terms: 'Documento A', privacy: 'Documento B' };

describe('LegalTabs', () => {
  it('links the two documents in order', () => {
    render(<LegalTabs current="terms" label="Rótulo de teste" titles={TITLES} />);

    const links = screen.getAllByRole('link');
    expect(links.map((link) => link.getAttribute('href'))).toEqual(['/termos', '/privacidade']);
    expect(links.map((link) => link.textContent)).toEqual(['Documento A', 'Documento B']);
  });

  it.each([
    ['terms', 'Documento A', 'Documento B'],
    ['privacy', 'Documento B', 'Documento A'],
  ] as const)('marks only the current one with aria-current (%s)', (current, active, other) => {
    render(<LegalTabs current={current} label="Rótulo de teste" titles={TITLES} />);

    expect(screen.getByRole('link', { name: active })).toHaveAttribute('aria-current', 'page');
    expect(screen.getByRole('link', { name: other })).not.toHaveAttribute('aria-current');
    expect(screen.getByRole('link', { name: active })).toHaveClass('bg-card', 'text-foreground');
  });

  it('names the navigation by its property', () => {
    render(<LegalTabs current="terms" label="Rótulo de teste" titles={TITLES} />);
    expect(screen.getByRole('navigation', { name: 'Rótulo de teste' })).toHaveClass('bg-muted');
  });

  it('has no text of its own, no target and no style attribute', () => {
    const { container } = render(
      <LegalTabs current="terms" label="Rótulo de teste" titles={TITLES} />,
    );

    expect(container.textContent).toBe('Documento ADocumento B');
    for (const link of within(screen.getByRole('navigation')).getAllByRole('link')) {
      expect(link).not.toHaveAttribute('target');
    }
    expect(container.querySelectorAll('[style]')).toHaveLength(0);
  });
});
