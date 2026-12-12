import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { PeriodToggle } from '@/components/charts/PeriodToggle';

/** 261211-canvas-charts U1, Step 20 (C7; BR5.6; NFR9.2). */
describe('PeriodToggle', () => {
  const options = ['1D', '7D', '30D'] as const;

  it('is a group named by its label with one pressed button', () => {
    render(
      <PeriodToggle groupLabel="Período" options={options} value="7D" onChange={() => undefined} />,
    );

    expect(screen.getByRole('group', { name: 'Período' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '7D' })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('button', { name: '1D' })).toHaveAttribute('aria-pressed', 'false');
    expect(screen.getAllByRole('button')).toHaveLength(3);
  });

  it('changes by click, by Tab and Enter and by Space, with native buttons', async () => {
    const user = userEvent.setup();
    const onChange = jest.fn();
    render(<PeriodToggle groupLabel="Período" options={options} value="1D" onChange={onChange} />);

    await user.tab();
    expect(screen.getByRole('button', { name: '1D' })).toHaveFocus();
    await user.tab();
    await user.keyboard('{Enter}');
    await user.tab();
    await user.keyboard(' ');
    await user.click(screen.getByRole('button', { name: '1D' }));

    expect(onChange.mock.calls.map(([value]) => value)).toEqual(['7D', '30D', '1D']);
    expect(
      screen.getAllByRole('button').every((button) => button.getAttribute('type') === 'button'),
    ).toBe(true);
  });

  it('has a touch area of 44 px, the focus ring of the theme and no style attribute', () => {
    const { container } = render(
      <PeriodToggle groupLabel="Período" options={options} value="1D" onChange={() => undefined} />,
    );

    for (const button of screen.getAllByRole('button')) {
      expect(button).toHaveClass('min-h-11', 'min-w-11', 'focus-visible:ring-ring');
    }
    expect(container.querySelectorAll('[style]')).toHaveLength(0);
  });
});
