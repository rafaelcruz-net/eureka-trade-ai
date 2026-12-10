import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { nativeControlClasses } from '@/components/ui/native-controls';

/**
 * 261206-frontend-redesign U1 (C2; BR1.7, BR1.8; AC1.2.2, AC5.1.5): Input, Label and the classes of the native controls
 * that the specs and tests drive.
 */
describe('Input and Label', () => {
  it('Label names the field it points to', () => {
    render(
      <>
        <Label htmlFor="f">Liquidez mínima (US$)</Label>
        <Input id="f" />
      </>,
    );

    expect(screen.getByLabelText('Liquidez mínima (US$)').tagName).toBe('INPUT');
  });

  it('Input is the native field with the border of 3:1 and the focus ring (AX-3)', () => {
    render(<Input aria-label="campo" />);

    expect(screen.getByRole('textbox')).toHaveClass(
      'border-input',
      'focus-visible:ring-2',
      'focus-visible:ring-ring',
    );
  });

  // 261210-restyle-v2 U1 (BR5.3; US1.5): the field of the canvas, 44 px high with a radius of 12 px (rounded-md).
  it('has the height and the radius of the field of the canvas', () => {
    render(<Input aria-label="campo" />);

    expect(screen.getByRole('textbox')).toHaveClass('h-11', 'rounded-md', 'bg-card');
    expect(nativeControlClasses.select).toContain('h-11');
  });

  it('passes the value, the type and the aria of the screen', async () => {
    const onChange = jest.fn();
    render(
      <Input aria-label="campo" aria-invalid="true" inputMode="decimal" onChange={onChange} />,
    );

    const field = screen.getByRole('textbox');
    await userEvent.type(field, '12');
    expect(onChange).toHaveBeenCalledTimes(2);
    expect(field).toHaveAttribute('inputmode', 'decimal');
    expect(field).toHaveClass('aria-invalid:border-destructive');
  });
});

describe('native controls', () => {
  it('a native select keeps selectOptions working with the classes of the theme', async () => {
    render(
      <select aria-label="Ordem" className={nativeControlClasses.select} defaultValue="">
        <option value="">—</option>
        <option value="ASC">Crescente</option>
      </select>,
    );

    const select = screen.getByRole('combobox', { name: 'Ordem' });
    await userEvent.selectOptions(select, 'ASC');
    expect(select).toHaveValue('ASC');
    expect(select).toHaveClass('border-input', 'focus-visible:ring-ring');
  });

  it('a native checkbox keeps check() working with the classes of the theme', async () => {
    render(<input type="checkbox" aria-label="Aceito" className={nativeControlClasses.checkbox} />);

    await userEvent.click(screen.getByRole('checkbox', { name: 'Aceito' }));
    expect(screen.getByRole('checkbox')).toBeChecked();
    expect(screen.getByRole('checkbox')).toHaveClass('accent-primary', 'focus-visible:ring-2');
  });

  it('a native radio keeps its group and the focus ring', async () => {
    render(
      <>
        <input type="radio" name="m" aria-label="PAPER" className={nativeControlClasses.radio} />
        <input type="radio" name="m" aria-label="REAL" className={nativeControlClasses.radio} />
      </>,
    );

    await userEvent.click(screen.getByRole('radio', { name: 'REAL' }));
    expect(screen.getByRole('radio', { name: 'REAL' })).toBeChecked();
    expect(screen.getByRole('radio', { name: 'PAPER' })).not.toBeChecked();
    expect(screen.getByRole('radio', { name: 'PAPER' })).toHaveClass('rounded-full');
  });
});
