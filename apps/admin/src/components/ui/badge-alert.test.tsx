import { render, screen } from '@testing-library/react';
import { CircleHelp } from 'lucide-react';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { Badge } from '@/components/ui/badge';

/** 261206-frontend-redesign U1 (C2; BR1.7, BR1.17, BR1.18; AC1.2.2, AC5.1.5): Badge and Alert of the UI kit. */
describe('Badge', () => {
  it('is a span for display only, with the state variant by default', () => {
    render(<Badge data-testid="b">Ativo</Badge>);

    const badge = screen.getByTestId('b');
    expect(badge.tagName).toBe('SPAN');
    expect(badge).toHaveClass('bg-muted');
    expect(badge).not.toHaveAttribute('tabindex');
  });

  it('the unknown variant shows the icon and the text the screen gives (never color alone)', () => {
    render(
      <Badge variant="unknown" data-testid="b">
        <CircleHelp aria-hidden="true" />
        unknown
      </Badge>,
    );

    const badge = screen.getByTestId('b');
    expect(badge).toHaveTextContent('unknown');
    expect(badge.querySelector('svg')).toHaveAttribute('aria-hidden', 'true');
    expect(badge).toHaveClass('text-unknown', 'border-unknown');
  });

  it.each([
    ['simulated', 'border-muted-foreground'],
    ['real', 'bg-real'],
    ['state', 'bg-muted'],
  ] as const)('the %s variant carries its classes', (variant, expected) => {
    render(
      <Badge variant={variant} data-testid="b">
        x
      </Badge>,
    );

    expect(screen.getByTestId('b')).toHaveClass(expected);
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
