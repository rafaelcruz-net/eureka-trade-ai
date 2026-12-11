import { render, screen } from '@testing-library/react';
import { CircleHelp } from 'lucide-react';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { Badge } from '@/components/ui/badge';

/**
 * 261206-frontend-redesign U1 (C2; BR1.7, BR1.17, BR1.18; AC1.2.2, AC5.1.5): Badge and Alert of the UI kit.
 *
 * 261210-restyle-v2 U4 (C3; BR2.1, BR2.2; US4.1, AC4.1.1): the Badge of the admin is the copy of the one of apps/web,
 * with six variants, each with the text and background pair of the theme (no hex, no icon of its own), `neutral` by
 * default and the `highlight` size. The old variants (`simulated`, `real` on --real, `unknown`, `state`) are gone; the
 * same behaviors are checked here with the six: a span for display only, the variant by default, the classes of each
 * variant, the text the screen gives (never color alone) and a hidden glyph the screen puts in its text.
 */
describe('Badge', () => {
  it('is a span for display only, with the neutral variant and the default size by default', () => {
    render(<Badge data-testid="b">Ativo</Badge>);

    const badge = screen.getByTestId('b');
    expect(badge.tagName).toBe('SPAN');
    expect(badge).toHaveAttribute('data-slot', 'badge');
    expect(badge).toHaveClass(
      'bg-badge-neutral-bg',
      'text-badge-neutral-fg',
      'rounded-sm',
      'text-xs',
    );
    expect(badge).not.toHaveAttribute('tabindex');
  });

  it.each(['paper', 'real', 'success', 'warning', 'error', 'neutral'] as const)(
    'the %s variant takes only its own pair of the theme',
    (variant) => {
      render(
        <Badge variant={variant} data-testid="b">
          x
        </Badge>,
      );

      const classes = screen.getByTestId('b').className.split(' ');
      expect(classes).toEqual(
        expect.arrayContaining([`bg-badge-${variant}-bg`, `text-badge-${variant}-fg`]),
      );
      expect(classes.filter((name) => /^(bg|text)-badge-/.test(name))).toHaveLength(2);
      expect(classes.some((name) => /#|\[rgb/.test(name))).toBe(false);
    },
  );

  it('has no icon of its own: it shows only the text the screen gives', () => {
    render(
      <Badge variant="neutral" data-testid="b">
        desconhecido
      </Badge>,
    );

    expect(screen.getByTestId('b').querySelector('svg')).toBeNull();
    expect(screen.getByTestId('b')).toHaveTextContent(/^desconhecido$/);
  });

  it('the highlight size is the same badge in 16 px with a radius of 8 px', () => {
    render(
      <Badge variant="error" size="highlight" data-testid="b">
        Ligado
      </Badge>,
    );

    expect(screen.getByTestId('b')).toHaveClass('text-base', 'rounded-[8px]', 'bg-badge-error-bg');
    expect(screen.getByTestId('b')).not.toHaveClass('text-xs');
  });

  it('keeps a hidden glyph the screen puts in its text (◆ REAL), and the class a screen adds', () => {
    render(
      <Badge variant="real" className="align-middle" data-testid="b">
        <span aria-hidden="true">◆</span> REAL
      </Badge>,
    );

    expect(screen.getByTestId('b')).toHaveTextContent('◆ REAL');
    expect(screen.getByTestId('b').querySelector('[aria-hidden="true"]')).toHaveTextContent('◆');
    expect(screen.getByTestId('b')).toHaveClass('align-middle');
  });
});

describe('Alert', () => {
  it('sets no role of its own: the screen keeps the role of today', () => {
    render(<Alert data-testid="a">Aviso</Alert>);

    expect(screen.getByTestId('a')).not.toHaveAttribute('role');
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('keeps the role and the data-testid the screen gives', () => {
    render(
      <Alert role="alert" variant="destructive" data-testid="login-rejected">
        <AlertTitle>Falhou</AlertTitle>
        <AlertDescription>Tente de novo.</AlertDescription>
      </Alert>,
    );

    const alert = screen.getByRole('alert');
    expect(alert).toHaveAttribute('data-testid', 'login-rejected');
    expect(alert).toHaveClass('border-l-destructive');
    expect(alert).toHaveTextContent('FalhouTente de novo.');
  });

  it.each([
    ['default', 'border-l-primary'],
    ['warning', 'border-l-warning'],
    ['real', 'border-l-real'],
  ] as const)('the %s variant marks its side', (variant, expected) => {
    render(<Alert variant={variant} data-testid="a" />);

    expect(screen.getByTestId('a')).toHaveClass(expected);
  });

  // 261210-restyle-v2 U4 (BR2.2, from U1 BR5.2): the warning takes the background and the border of the theme.
  it('the warning variant takes the warning background and border of the theme', () => {
    render(<Alert variant="warning" data-testid="a" />);

    expect(screen.getByTestId('a')).toHaveClass('bg-warning-background', 'border-warning-border');
    expect(screen.getByTestId('a')).not.toHaveClass('bg-card');
  });

  it('makes room for an icon placed before the text', () => {
    render(
      <Alert data-testid="a">
        <CircleHelp aria-hidden="true" />
        <AlertDescription>Fonte simulada</AlertDescription>
      </Alert>,
    );

    expect(screen.getByTestId('a')).toHaveClass('has-[>svg]:grid-cols-[1rem_1fr]');
    expect(screen.getByTestId('a').querySelector('svg')).toHaveAttribute('aria-hidden', 'true');
  });
});
