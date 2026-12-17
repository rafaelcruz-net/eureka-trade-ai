import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import Link from 'next/link';
import {
  CanvasButton,
  canvasButtonVariants,
  canvasTextLinkClasses,
} from '@/components/ui/canvas/button';
import { textLinkClasses } from '@/components/screen-classes';

/**
 * 261216-web-canvas-fidelity U1 (BR1.2, BR1.4, BR1.5; US1.2; Estilo, WebTop, Entrar): the button of the canvas, only
 * in apps/web. A pill, never underlined; four variants and the four sizes of the boards.
 */
describe('CanvasButton', () => {
  it('renders a native button, primary and 44 px by default, and passes the click', async () => {
    const onClick = jest.fn();
    render(
      <CanvasButton type="button" onClick={onClick}>
        Salvar
      </CanvasButton>,
    );

    const button = screen.getByRole('button', { name: 'Salvar' });
    expect(button.tagName).toBe('BUTTON');
    expect(button).toHaveClass(
      'rounded-full',
      'bg-primary',
      'text-primary-foreground',
      'font-bold',
    );
    expect(button).toHaveClass('min-h-11', 'px-5', 'text-base');
    await userEvent.click(button);
    expect(onClick).toHaveBeenCalledTimes(1);
  });

  it.each([
    ['primary', ['bg-primary', 'font-bold']],
    ['secondary', ['border', 'border-btn-border', 'bg-card', 'font-semibold']],
    ['quiet', ['bg-transparent', 'text-text-secondary', 'font-semibold']],
    ['money', ['bg-destructive', 'font-bold']],
  ] as const)('the %s variant carries the classes of the canvas', (variant, expected) => {
    render(<CanvasButton variant={variant}>x</CanvasButton>);

    expect(screen.getByRole('button')).toHaveClass(...expected);
  });

  it.each([
    ['sm', ['min-h-10', 'px-4', 'text-sm']],
    ['md', ['min-h-11', 'px-5', 'text-base']],
    ['lg', ['min-h-13', 'px-6', 'text-[1rem]', 'font-bold']],
    ['toggle', ['min-h-10', 'px-3.5', 'text-sm']],
  ] as const)('the %s size is the one of the boards', (size, expected) => {
    render(<CanvasButton size={size}>x</CanvasButton>);

    expect(screen.getByRole('button')).toHaveClass(...expected);
  });

  it('never underlines a link drawn as a button, in any variant and size', () => {
    for (const variant of ['primary', 'secondary', 'quiet', 'money'] as const) {
      for (const size of ['sm', 'md', 'lg', 'toggle'] as const) {
        const classes = canvasButtonVariants({ variant, size }).split(' ');
        expect(classes).toContain('no-underline');
        expect(classes).not.toContain('underline');
        expect(classes.some((name) => name.startsWith('hover:underline'))).toBe(false);
      }
    }
    render(
      <CanvasButton asChild variant="secondary">
        <Link href="/bots/new">Criar bot</Link>
      </CanvasButton>,
    );
    const link = screen.getByRole('link', { name: 'Criar bot' });
    expect(link.tagName).toBe('A');
    expect(link).toHaveAttribute('href', '/bots/new');
    expect(link).toHaveClass('no-underline', 'rounded-full', 'border-btn-border');
  });

  it('gives a text link the link color of the theme, underlined, darker on hover, never text-primary', () => {
    expect(canvasTextLinkClasses.split(' ')).toEqual([
      'text-link',
      'underline',
      'hover:text-link-hover',
    ]);
    expect(textLinkClasses).toBe(canvasTextLinkClasses);
    expect(canvasTextLinkClasses).not.toMatch(/text-primary/);
  });

  it('is disabled with the reduced opacity and draws the focus ring of the theme', () => {
    render(<CanvasButton disabled>x</CanvasButton>);

    const button = screen.getByRole('button');
    expect(button).toBeDisabled();
    expect(button).toHaveClass(
      'disabled:opacity-60',
      'focus-visible:ring-2',
      'focus-visible:ring-ring',
      'focus-visible:ring-offset-2',
    );
  });

  it('lets a screen add a class and never writes a style attribute', () => {
    render(<CanvasButton className="w-full">x</CanvasButton>);

    const button = screen.getByRole('button');
    expect(button).toHaveClass('w-full', 'min-h-11');
    expect(button).not.toHaveAttribute('style');
  });
});
