import { render, screen } from '@testing-library/react';
import { PageHeading } from '@/components/ui/page-heading';

/**
 * 261213-canvas-fidelity U1 (contracts C3 and C4; BR1.1, BR2.3, BR2.7, BR2.11, BR6.3; NFR12.7): the single h1 of the
 * frames. The same file is in apps/admin.
 */
describe('PageHeading', () => {
  it('renders one h1 with the id and the data-testid it receives', () => {
    render(
      <PageHeading id="scanner-title" testId="scanner-title">
        Scanner
      </PageHeading>,
    );
    const heading = screen.getByRole('heading', { level: 1, name: 'Scanner' });
    expect(heading).toHaveAttribute('id', 'scanner-title');
    expect(heading).toHaveAttribute('data-testid', 'scanner-title');
    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
  });

  it('carries the title class of the canvas: bold with the -0.02em tracking', () => {
    render(<PageHeading id="t">Conta</PageHeading>);
    const heading = screen.getByRole('heading', { level: 1 });
    expect(heading).toHaveClass('font-bold', 'tracking-title', 'text-2xl');
    expect(heading).not.toHaveClass('font-semibold');
  });

  it('draws the tag INSIDE the h1, after the text', () => {
    render(
      <PageHeading id="bot-title" tag={<span data-testid="bot-mode-badge">SIMULADO</span>}>
        Meu bot
      </PageHeading>,
    );
    const heading = screen.getByRole('heading', { level: 1 });
    const badge = screen.getByTestId('bot-mode-badge');
    expect(heading).toContainElement(badge);
    expect(heading).toHaveTextContent('Meu botSIMULADO');
    expect(heading.lastElementChild).toBe(badge);
  });

  it('draws no badge without a tag, and none with a null tag', () => {
    const { rerender } = render(<PageHeading id="bots">Bots PAPER</PageHeading>);
    expect(screen.getByRole('heading', { level: 1 }).children).toHaveLength(0);
    rerender(
      <PageHeading id="bots" tag={null}>
        Bots PAPER
      </PageHeading>,
    );
    expect(screen.getByRole('heading', { level: 1 }).children).toHaveLength(0);
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(/^Bots PAPER$/);
  });

  it('with focusKey, takes tabIndex=-1 and the focus on mount and on every change of the key', () => {
    const { rerender } = render(
      <>
        <button type="button">antes</button>
        <PageHeading id="request" focusKey="loading">
          Pedido
        </PageHeading>
      </>,
    );
    const heading = screen.getByRole('heading', { level: 1 });
    expect(heading).toHaveAttribute('tabindex', '-1');
    expect(heading).toHaveFocus();
    screen.getByRole('button', { name: 'antes' }).focus();
    rerender(
      <>
        <button type="button">antes</button>
        <PageHeading id="request" focusKey="loading">
          Pedido
        </PageHeading>
      </>,
    );
    expect(screen.getByRole('button', { name: 'antes' })).toHaveFocus();
    rerender(
      <>
        <button type="button">antes</button>
        <PageHeading id="request" focusKey="ready">
          Pedido 42
        </PageHeading>
      </>,
    );
    expect(screen.getByRole('heading', { level: 1 })).toHaveFocus();
  });

  it('with focusable, only takes tabIndex=-1, without moving the focus; without both, no tabIndex', () => {
    const { rerender } = render(
      <PageHeading id="pnl-title" focusable>
        P&L PAPER
      </PageHeading>,
    );
    const heading = screen.getByRole('heading', { level: 1 });
    expect(heading).toHaveAttribute('tabindex', '-1');
    expect(heading).not.toHaveFocus();
    rerender(<PageHeading id="pnl-title">P&L PAPER</PageHeading>);
    expect(screen.getByRole('heading', { level: 1 })).not.toHaveAttribute('tabindex');
  });

  it('renders no style attribute (NFR12.7)', () => {
    const { container } = render(
      <PageHeading id="t" tag={<span>REAL</span>} focusKey="k">
        Título
      </PageHeading>,
    );
    expect(container.querySelectorAll('[style]')).toHaveLength(0);
  });

  // 261213-canvas-fidelity U5 (BR1.4, BR12.10): the note of the admin frame describes the h1.
  it('points aria-describedby at the element it receives in describedBy', () => {
    render(
      <>
        <PageHeading id="t" describedBy="t-note">
          Estado do sistema
        </PageHeading>
        <p id="t-note">Nenhum dado pessoal nesta área.</p>
      </>,
    );
    const heading = screen.getByRole('heading', { level: 1 });
    expect(heading).toHaveAttribute('aria-describedby', 't-note');
    expect(heading).toHaveAccessibleDescription('Nenhum dado pessoal nesta área.');
  });

  it('has no aria-describedby without describedBy', () => {
    render(<PageHeading id="t">Scanner</PageHeading>);
    expect(screen.getByRole('heading', { level: 1 })).not.toHaveAttribute('aria-describedby');
  });
});
