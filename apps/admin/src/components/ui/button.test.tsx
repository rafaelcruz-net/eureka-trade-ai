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
    // 261210-restyle-v2 U4 (BR2.2): the copied Button is 44 px high by default (h-11); the same override behaviour.
    expect(screen.getByRole('button')).not.toHaveClass('h-11');
  });

  // 261210-restyle-v2 U4 (BR2.2; from U1 BR5.3, BR5.4): the pill of the canvas, 44 px high, with the ring offset of 2 px.
  it('is a pill of 44 px with the ring of 2 px and 2 px of offset', () => {
    render(<Button>x</Button>);

    expect(screen.getByRole('button')).toHaveClass(
      'rounded-full',
      'h-11',
      'focus-visible:ring-offset-2',
      'focus-visible:ring-offset-background',
    );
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
    // 261210-restyle-v2 U4 (BR2.2): the sizes of the copied Button, 40 px small, 52 px large, 44 px square icon.
    expect(buttonVariants({ size: 'sm' })).toContain('h-10');
    expect(buttonVariants({ size: 'lg' })).toContain('h-13');
    expect(buttonVariants({ size: 'icon' })).toContain('size-11');
  });

  // Regression of the red ci 279c50b (smoke, real-ui): the specs read outlineStyle on a focused button, so the button
  // keeps the global :focus-visible outline (AX-3) and draws its ring over it instead of removing the outline.
  it('never removes the focus outline', () => {
    expect(buttonVariants().split(' ')).not.toContain('outline-none');
    expect(buttonVariants({ variant: 'outline' }).split(' ')).not.toContain('outline-none');
  });
});
