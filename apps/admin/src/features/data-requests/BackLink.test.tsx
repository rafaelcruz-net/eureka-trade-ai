import { render, screen } from '@testing-library/react';
import { BackLink } from '@/features/data-requests/BackLink';

/**
 * 261213-canvas-fidelity U5 (BR9.2, BR9.3; NFR12.4): the link back to the list of the requests. The label and the
 * data-testid come by property (test labels here prove it has no text of its own).
 */
describe('BackLink', () => {
  it('points at the list of the requests', () => {
    render(<BackLink label="Rótulo de teste" testId="back-a" />);
    expect(screen.getByRole('link')).toHaveAttribute('href', '/pedidos');
  });

  it('takes the data-testid by property', () => {
    render(<BackLink label="Rótulo de teste" testId="back-b" />);
    expect(screen.getByTestId('back-b')).toBe(screen.getByRole('link'));
  });

  it('is named only by its label, the arrow hidden from assistive technology', () => {
    render(<BackLink label="Rótulo de teste" testId="back-a" />);
    const link = screen.getByRole('link', { name: 'Rótulo de teste' });
    expect(link.querySelector('svg')).toHaveAttribute('aria-hidden', 'true');
    expect(link.textContent).toBe('Rótulo de teste');
  });

  it('opens in the same tab and has no style attribute', () => {
    const { container } = render(<BackLink label="Rótulo de teste" testId="back-a" />);
    expect(screen.getByRole('link')).not.toHaveAttribute('target');
    expect(container.querySelectorAll('[style]')).toHaveLength(0);
  });

  it('puts the arrow before the text', () => {
    render(<BackLink label="Rótulo de teste" testId="back-a" />);
    expect(screen.getByRole('link').firstElementChild?.tagName.toLowerCase()).toBe('svg');
  });
});
