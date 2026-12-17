import { render, screen } from '@testing-library/react';
import { StatusDot } from '@/components/ui/canvas/status-dot';

/** 261216-web-canvas-fidelity U2 (BR2.8; board Main): the state of a bot with a dot and its text, only in apps/web. */
describe('StatusDot', () => {
  it('writes the state as text beside the dot', () => {
    render(
      <StatusDot tone="active" testId="state">
        Ativo
      </StatusDot>,
    );

    expect(screen.getByTestId('state')).toHaveTextContent('Ativo');
  });

  it('the dot is decorative and never the only signal', () => {
    render(
      <StatusDot tone="idle" testId="state">
        Pausado
      </StatusDot>,
    );

    const dot = screen.getByTestId('state').querySelector('[aria-hidden="true"]');
    expect(dot).not.toBeNull();
    expect(dot).toHaveTextContent('');
    expect(screen.getByText('Pausado')).toBeVisible();
  });

  it('an active bot has the gain color of the theme', () => {
    render(
      <StatusDot tone="active" testId="state">
        Ativo
      </StatusDot>,
    );

    const dot = screen.getByTestId('state').querySelector('[aria-hidden="true"]');
    expect(dot).toHaveClass('size-2', 'rounded-full', 'bg-gain');
    expect(screen.getByTestId('state')).toHaveAttribute('data-tone', 'active');
  });

  it('the other states have the flat color of the theme', () => {
    render(
      <StatusDot tone="idle" testId="state">
        Encerrando
      </StatusDot>,
    );

    expect(screen.getByTestId('state').querySelector('[aria-hidden="true"]')).toHaveClass(
      'bg-trend-flat',
    );
  });

  it('keeps 8 px between the dot and the text, without a style attribute', () => {
    render(
      <StatusDot tone="active" testId="state" className="font-medium">
        Ativo
      </StatusDot>,
    );

    expect(screen.getByTestId('state')).toHaveClass(
      'inline-flex',
      'items-center',
      'gap-2',
      'font-medium',
    );
    expect(screen.getByTestId('state').outerHTML).not.toContain('style=');
  });
});
