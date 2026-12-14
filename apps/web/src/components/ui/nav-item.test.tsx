import { fireEvent, render, screen } from '@testing-library/react';
import { Wallet } from 'lucide-react';
import { NavItem } from '@/components/ui/nav-item';

/**
 * 261213-canvas-fidelity U1 (contracts C3 and C4; BR2.4, BR2.12, BR6.3; NFR12.7): an item of the main navigation. The
 * same file is in apps/admin.
 */
describe('NavItem', () => {
  it('draws the icon before the text, decorative (aria-hidden), 20 px with a stroke of 1.8', () => {
    render(<NavItem href="/scanner" icon={Wallet} label="Scanner" current={false} />);
    const link = screen.getByRole('link');
    const icon = link.querySelector('svg');
    expect(icon).not.toBeNull();
    expect(icon).toHaveAttribute('aria-hidden', 'true');
    expect(icon).toHaveClass('size-5');
    expect(icon).toHaveAttribute('stroke-width', '1.8');
    expect(link.firstElementChild).toBe(icon);
  });

  it('names the link with the text of the item only', () => {
    render(<NavItem href="/pnl" icon={Wallet} label="P&L PAPER" current={false} />);
    expect(screen.getByRole('link', { name: 'P&L PAPER' })).toBeInTheDocument();
  });

  it('puts aria-current="page" only on the current item, in the color of its tone', () => {
    const { rerender } = render(
      <NavItem href="/" icon={Wallet} label="Painel" current={false} testId="item" />,
    );
    expect(screen.getByTestId('item')).not.toHaveAttribute('aria-current');
    rerender(<NavItem href="/" icon={Wallet} label="Painel" current testId="item" />);
    expect(screen.getByTestId('item')).toHaveAttribute('aria-current', 'page');
    expect(screen.getByTestId('item')).toHaveClass('bg-accent', 'text-accent-foreground');
    rerender(
      <NavItem href="/" icon={Wallet} label="Painel" current tone="neutral" testId="item" />,
    );
    expect(screen.getByTestId('item')).toHaveClass('bg-muted', 'text-foreground');
    expect(screen.getByTestId('item')).not.toHaveClass('bg-accent');
  });

  it('draws the optional badge at the right of the text, inside the link', () => {
    const { rerender } = render(
      <NavItem
        href="/real"
        icon={Wallet}
        label="Carteira do bot"
        current={false}
        badge={<span data-testid="nav-badge">REAL</span>}
      />,
    );
    expect(screen.getByRole('link')).toContainElement(screen.getByTestId('nav-badge'));
    expect(screen.getByRole('link')).toHaveTextContent('Carteira do bot REAL');
    rerender(<NavItem href="/real" icon={Wallet} label="Carteira do bot" current={false} />);
    expect(screen.queryByTestId('nav-badge')).toBeNull();
    expect(screen.getByRole('link')).toHaveTextContent(/^Carteira do bot$/);
  });

  it('points at its href, keeps the 44 px target and the focus ring, and calls onClick', () => {
    const onClick = jest.fn((event: { preventDefault: () => void }) => event.preventDefault());
    render(<NavItem href="/conta" icon={Wallet} label="Conta" current={false} onClick={onClick} />);
    const link = screen.getByRole('link', { name: 'Conta' });
    expect(link).toHaveAttribute('href', '/conta');
    expect(link).toHaveClass('min-h-11', 'focus-visible:ring-2', 'focus-visible:ring-ring');
    fireEvent.click(link);
    expect(onClick).toHaveBeenCalledTimes(1);
  });

  it('renders no style attribute (NFR12.7)', () => {
    const { container } = render(
      <NavItem
        href="/real"
        icon={Wallet}
        label="Carteira do bot"
        current
        badge={<span>REAL</span>}
      />,
    );
    expect(container.querySelectorAll('[style]')).toHaveLength(0);
  });
});
