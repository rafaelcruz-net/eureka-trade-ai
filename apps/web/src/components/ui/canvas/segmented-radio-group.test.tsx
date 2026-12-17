import { fireEvent, render, screen } from '@testing-library/react';
import { SegmentedRadioGroup } from '@/components/ui/canvas/segmented-radio-group';

/** 261216-web-canvas-fidelity U3, Step 11 (BR3.14; board WebPnl; D3-5): the segmented radios, only in apps/web. */
const OPTIONS = [
  { value: 'today', label: 'Hoje', testId: 'period-today' },
  { value: '7d', label: '7 dias' },
  { value: 'all', label: 'Tudo' },
] as const;

function renderGroup(value: 'today' | '7d' | 'all' = '7d', onChange = jest.fn()) {
  render(
    <SegmentedRadioGroup
      legend="Período"
      name="period"
      options={OPTIONS}
      value={value}
      onChange={onChange}
      testId="periods"
    />,
  );
  return onChange;
}

describe('SegmentedRadioGroup', () => {
  it('is a group named by its legend, with one native radio per option in order', () => {
    renderGroup();

    const group = screen.getByRole('group', { name: 'Período' });
    expect(group.tagName).toBe('FIELDSET');
    expect(group).toBe(screen.getByTestId('periods'));
    expect(screen.getAllByRole('radio').map((radio) => radio.getAttribute('value'))).toEqual([
      'today',
      '7d',
      'all',
    ]);
  });

  it('keeps the legend for screen readers only', () => {
    renderGroup();

    expect(screen.getByText('Período')).toHaveClass('sr-only');
  });

  it('checks the chosen option and names each radio by its label', () => {
    renderGroup('7d');

    expect(screen.getByRole('radio', { name: '7 dias' })).toBeChecked();
    expect(screen.getByRole('radio', { name: 'Hoje' })).not.toBeChecked();
  });

  it('calls onChange with the value of the option checked by a click, as check() does', () => {
    const onChange = renderGroup('7d');

    fireEvent.click(screen.getByRole('radio', { name: 'Tudo' }));

    expect(onChange).toHaveBeenCalledWith('all');
  });

  it('keeps the radios focusable while transparent, and the data-testid of an option', () => {
    renderGroup();

    const today = screen.getByTestId('period-today');
    today.focus();
    expect(today).toHaveFocus();
    expect(today).toHaveClass('opacity-0', 'appearance-none');
  });

  it('lays each radio over its whole pill, never sr-only, so the pointer of check() lands on the input', () => {
    renderGroup();

    for (const radio of screen.getAllByRole('radio')) {
      // An sr-only radio (1 px, clipped) left the <label> over it: "<label> intercepts pointer events" (CI 50144059345).
      expect(radio).not.toHaveClass('sr-only');
      expect(radio).toHaveClass('absolute', 'inset-0', 'h-full', 'w-full', 'cursor-pointer');
      // The pill is the containing block of the radio and keeps the focus ring of the input.
      expect(radio.closest('label')).toHaveClass('relative', 'has-[input:focus-visible]:ring-2');
    }
  });

  it('draws the chosen option on the active segment, by the checked input', () => {
    renderGroup();

    const label = screen.getByRole('radio', { name: '7 dias' }).closest('label');
    expect(label).toHaveClass(
      'has-[input:checked]:bg-segment-active',
      'min-h-9',
      'px-4',
      'text-sm',
    );
  });

  it('renders no style attribute', () => {
    renderGroup();

    expect(document.querySelector('[style]')).toBeNull();
  });
});
