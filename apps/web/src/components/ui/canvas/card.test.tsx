import { render, screen } from '@testing-library/react';
import {
  CanvasCard,
  canvasCardTitleClasses,
  canvasCardVariants,
} from '@/components/ui/canvas/card';

/**
 * 261216-web-canvas-fidelity U1 (BR1.3, BR1.5; US1.2; Estilo, Entrar): the cards of the canvas, only in apps/web.
 */
describe('CanvasCard', () => {
  it('draws the card of a screen: border, radius 20, 20 px then 24 px from 768 px, no shadow', () => {
    render(<CanvasCard data-testid="card">x</CanvasCard>);

    const card = screen.getByTestId('card');
    expect(card.tagName).toBe('DIV');
    expect(card).toHaveClass('border', 'border-border', 'bg-card', 'rounded-lg', 'p-5', 'md:p-6');
    expect(card.className).not.toMatch(/shadow/);
  });

  it('draws the large card of the entry: radius 24, 36 px, gap of 20 px and the shadow of the theme', () => {
    render(
      <CanvasCard size="large" data-testid="card">
        x
      </CanvasCard>,
    );

    const card = screen.getByTestId('card');
    expect(card).toHaveClass('rounded-xl', 'p-9', 'gap-5', 'shadow-(--shadow-card-lg)');
    expect(card).not.toHaveClass('rounded-lg');
  });

  it('takes its shadow only from a variable of the theme, never from a default or loose shadow', () => {
    const large = canvasCardVariants({ size: 'large' });
    expect(large).toMatch(/shadow-\(--shadow-card-lg\)/);
    expect(large).not.toMatch(/shadow-(?:sm|md|lg|xl|2xl)\b|shadow-\[/);
  });

  it('renders a <section> when the card is a named region of its screen', () => {
    render(
      <CanvasCard as="section" aria-labelledby="title">
        <h2 id="title" className={canvasCardTitleClasses}>
          Bots
        </h2>
      </CanvasCard>,
    );

    const region = screen.getByRole('region', { name: 'Bots' });
    expect(region.tagName).toBe('SECTION');
    expect(screen.getByRole('heading', { name: 'Bots' })).toHaveClass('text-card-title');
  });

  it('never grows past its column and lets a screen add a class, without a style attribute', () => {
    render(
      <CanvasCard className="max-w-form" data-testid="card">
        x
      </CanvasCard>,
    );

    const card = screen.getByTestId('card');
    expect(card).toHaveClass('min-w-0', 'max-w-form');
    expect(card).not.toHaveAttribute('style');
  });
});
