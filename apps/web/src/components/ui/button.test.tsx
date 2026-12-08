import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Button, buttonVariants } from '@/components/ui/button';

/** 261206-frontend-redesign U1 (C2; BR1.7; AC1.2.2, AC1.2.3, AC5.1.5): the Button of the UI kit. */
describe('Button', () => {
  it('renders a native button with the default variant and passes the click', async () => {
    const onClick = jest.fn();
    render(
      <Button type="button" onClick={onClick}>
        Salvar
      </Button>,
    );

    const button = screen.getByRole('button', { name: 'Salvar' });
    expect(button.tagName).toBe('BUTTON');
    expect(button).toHaveClass('bg-primary', 'text-primary-foreground');
    await userEvent.click(button);
    expect(onClick).toHaveBeenCalledTimes(1);
  });

  it.each([
    ['secondary', 'bg-secondary'],
    ['outline', 'border-input'],
    ['ghost', 'hover:bg-accent'],
    ['destructive', 'bg-destructive'],
    ['link', 'text-primary'],
  ] as const)('the %s variant carries its classes', (variant, expected) => {
    render(<Button variant={variant}>x</Button>);

    expect(screen.getByRole('button')).toHaveClass(expected);
  });

  it('draws the focus ring of the theme (AX-3)', () => {
    render(<Button>x</Button>);

    expect(screen.getByRole('button')).toHaveClass(
      'focus-visible:ring-2',
      'focus-visible:ring-ring',
    );
  });

  it('with asChild hands its classes to the child instead of rendering a button', () => {
    render(
      <Button asChild variant="outline">
        <a href="/scanner">Abrir scanner</a>
      </Button>,
    );

    const link = screen.getByRole('link', { name: 'Abrir scanner' });
    expect(link).toHaveClass('border-input');
    expect(screen.queryByRole('button')).toBeNull();
  });

  it('a className of the screen wins over the class of the same group', () => {
    render(<Button className="h-12">x</Button>);

    expect(screen.getByRole('button')).toHaveClass('h-12');
    expect(screen.getByRole('button')).not.toHaveClass('h-9');
  });

  it('keeps aria and data attributes, and a disabled button sends nothing', async () => {
    const onClick = jest.fn();
    render(
      <Button disabled aria-label="Pausar o bot" data-testid="b" onClick={onClick}>
        Pausar
      </Button>,
    );

    await userEvent.click(screen.getByTestId('b'));
    expect(onClick).not.toHaveBeenCalled();
    expect(screen.getByRole('button', { name: 'Pausar o bot' })).toBeDisabled();
  });

  it('exposes the sizes for the screens that compose their own element', () => {
    expect(buttonVariants({ size: 'sm' })).toContain('h-8');
    expect(buttonVariants({ size: 'icon' })).toContain('size-9');
  });

  // Regression of the red ci 279c50b (smoke, real-ui): the specs read outlineStyle on a focused button, so the button
  // keeps the global :focus-visible outline (AX-3) and draws its ring over it instead of removing the outline.
  it('never removes the focus outline', () => {
    expect(buttonVariants().split(' ')).not.toContain('outline-none');
    expect(buttonVariants({ variant: 'outline' }).split(' ')).not.toContain('outline-none');
  });
});
