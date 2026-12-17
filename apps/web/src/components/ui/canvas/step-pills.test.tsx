import { render, screen, within } from '@testing-library/react';
import { StepPills } from '@/components/ui/canvas/step-pills';

/** 261216-web-canvas-fidelity U3, Step 11 (BR3.11; board WebBotNovo): the pills of the steps, only in apps/web. */
const STEPS = [
  { label: 'Estratégia', state: 'done' },
  { label: 'Seleção de tokens', state: 'current' },
  { label: 'Saldo virtual', state: 'upcoming' },
] as const;

describe('StepPills', () => {
  it('is an ordered list named by the screen, one item per step in order', () => {
    render(<StepPills label="Etapas" steps={STEPS} testId="steps" />);

    const list = screen.getByRole('list', { name: 'Etapas' });
    expect(list.tagName).toBe('OL');
    expect(list).toBe(screen.getByTestId('steps'));
    expect(
      within(list)
        .getAllByRole('listitem')
        .map((item) => item.textContent),
    ).toEqual(['1Estratégia', '2Seleção de tokens', '3Saldo virtual']);
  });

  it('marks only the current step with aria-current="step"', () => {
    render(<StepPills label="Etapas" steps={STEPS} />);

    const items = screen.getAllByRole('listitem');
    expect(items[1]).toHaveAttribute('aria-current', 'step');
    expect(items[0]).not.toHaveAttribute('aria-current');
    expect(items[2]).not.toHaveAttribute('aria-current');
  });

  it('keeps the number of each step decorative', () => {
    render(<StepPills label="Etapas" steps={STEPS} />);

    const dots = screen.getAllByText(/^[0-9]$/);
    expect(dots).toHaveLength(3);
    dots.forEach((dot) => expect(dot).toHaveAttribute('aria-hidden', 'true'));
  });

  it('gives the current step the colors of the PAPER mode, a done one those of success, the next ones the muted text', () => {
    render(<StepPills label="Etapas" steps={STEPS} />);

    const items = screen.getAllByRole('listitem');
    expect(items[1]).toHaveClass('bg-badge-paper-bg', 'text-badge-paper-fg');
    expect(items[0]).toHaveClass('bg-badge-success-bg', 'text-badge-success-fg');
    expect(items[2]).toHaveClass('text-muted-foreground');
    expect(items.map((item) => item.getAttribute('data-state'))).toEqual([
      'done',
      'current',
      'upcoming',
    ]);
  });

  it('renders no style attribute', () => {
    const { container } = render(<StepPills label="Etapas" steps={STEPS} />);

    expect(container.querySelector('[style]')).toBeNull();
  });
});
