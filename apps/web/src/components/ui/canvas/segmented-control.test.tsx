import { fireEvent, render, screen } from '@testing-library/react';
import { SegmentedControl } from '@/components/ui/canvas/segmented-control';

/**
 * 261216-web-canvas-fidelity U2 (BR2.11, BR2.14; boards Main and Scanner): the segmented control of the canvas, only in
 * apps/web.
 */
const OPTIONS = [
  { value: '1D', label: '1D' },
  { value: '7D', label: '7D' },
  { value: '30D', label: '30D' },
] as const;

function renderControl(value: '1D' | '7D' | '30D' = '7D', onChange = jest.fn()) {
  render(
    <SegmentedControl
      label="Período"
      options={OPTIONS}
      value={value}
      onChange={onChange}
      testId="segments"
    />,
  );
  return onChange;
}

describe('SegmentedControl', () => {
  it('is a group named for screen readers, with one button per option in order', () => {
    renderControl();

    const group = screen.getByRole('group', { name: 'Período' });
    expect(group).toBe(screen.getByTestId('segments'));
    expect(screen.getAllByRole('button').map((button) => button.textContent)).toEqual([
      '1D',
      '7D',
      '30D',
    ]);
  });

  it('says on every button whether it is the chosen one with aria-pressed', () => {
    renderControl('7D');

    expect(screen.getByRole('button', { name: '7D' })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('button', { name: '1D' })).toHaveAttribute('aria-pressed', 'false');
    expect(screen.getByRole('button', { name: '30D' })).toHaveAttribute('aria-pressed', 'false');
  });

  it('calls onChange with the value of another option and never with the chosen one', () => {
    const onChange = renderControl('7D');

    fireEvent.click(screen.getByRole('button', { name: '30D' }));
    fireEvent.click(screen.getByRole('button', { name: '7D' }));

    expect(onChange).toHaveBeenCalledTimes(1);
    expect(onChange).toHaveBeenCalledWith('30D');
  });

  it('draws the pill of the canvas on the chip surface with 4 px around and between the buttons', () => {
    renderControl();

    expect(screen.getByTestId('segments')).toHaveClass(
      'inline-flex',
      'gap-1',
      'rounded-full',
      'bg-muted',
      'p-1',
    );
  });

  it('draws each button 32 px high, 0 14 px, 13 px 600, and the chosen one on the active segment with its shadow', () => {
    renderControl();

    const button = screen.getByRole('button', { name: '7D' });
    expect(button).toHaveClass(
      'min-h-8',
      'px-3.5',
      'rounded-full',
      'text-support',
      'font-semibold',
    );
    expect(button).toHaveClass(
      'aria-pressed:bg-segment-active',
      'aria-pressed:text-foreground',
      'aria-pressed:shadow-(--shadow-segment)',
    );
    expect(button).toHaveAttribute('type', 'button');
  });

  it('has no style attribute and takes the classes of the screen', () => {
    render(
      <SegmentedControl
        label="Intervalo"
        options={[{ value: '1h', label: '1h' }]}
        value="1h"
        onChange={jest.fn()}
        className="self-start"
        testId="interval"
      />,
    );

    const group = screen.getByTestId('interval');
    expect(group).toHaveClass('self-start');
    expect(group.outerHTML).not.toContain('style=');
  });
});
