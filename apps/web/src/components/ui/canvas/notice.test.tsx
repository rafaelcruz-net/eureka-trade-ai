import { render, screen } from '@testing-library/react';
import { ShieldCheck } from 'lucide-react';
import { CanvasNotice } from '@/components/ui/canvas/notice';

/**
 * 261216-web-canvas-fidelity U1 (BR1.3, BR1.5; US1.2; Entrar, Estilo): the notice of the canvas, only in apps/web.
 */
describe('CanvasNotice', () => {
  it('draws the notice of the canvas: chip surface, radius 14, 14 px, support color, no border', () => {
    render(<CanvasNotice data-testid="notice">Texto</CanvasNotice>);

    const notice = screen.getByTestId('notice');
    expect(notice).toHaveClass(
      'flex',
      'gap-3',
      'rounded-inner',
      'bg-muted',
      'p-3.5',
      'text-sm',
      'text-text-secondary',
    );
    expect(notice.className).not.toMatch(/\bborder\b/);
  });

  it('draws the icon at 20 px with a stroke of 1.8, hidden from assistive technology', () => {
    render(
      <CanvasNotice icon={ShieldCheck} data-testid="notice">
        <p>Nunca pedimos sua frase secreta.</p>
      </CanvasNotice>,
    );

    const icon = screen.getByTestId('notice').querySelector('svg');
    expect(icon).not.toBeNull();
    expect(icon).toHaveAttribute('aria-hidden', 'true');
    expect(icon).toHaveAttribute('stroke-width', '1.8');
    expect(icon).toHaveClass('size-5', 'flex-none');
  });

  it('has no role of its own and takes the role the screen passes', () => {
    const { rerender } = render(<CanvasNotice data-testid="notice">Texto</CanvasNotice>);
    expect(screen.getByTestId('notice')).not.toHaveAttribute('role');

    rerender(
      <CanvasNotice role="status" data-testid="notice">
        Texto
      </CanvasNotice>,
    );
    expect(screen.getByRole('status')).toHaveTextContent('Texto');
  });

  it('renders without an icon and the text is the whole accessible content', () => {
    render(<CanvasNotice role="note">Só o texto</CanvasNotice>);

    const note = screen.getByRole('note');
    expect(note.querySelector('svg')).toBeNull();
    expect(note).toHaveTextContent('Só o texto');
  });

  it('lets a screen add a class and never writes a style attribute', () => {
    const { container } = render(
      <CanvasNotice icon={ShieldCheck} className="mt-2" data-testid="notice">
        Texto
      </CanvasNotice>,
    );

    expect(screen.getByTestId('notice')).toHaveClass('mt-2', 'rounded-inner');
    expect(container.querySelector('[style]')).toBeNull();
  });
});
