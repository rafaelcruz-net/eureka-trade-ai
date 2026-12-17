import { fireEvent, render, screen } from '@testing-library/react';
import { OptionCard } from '@/components/ui/canvas/option-card';

/** 261216-web-canvas-fidelity U3, Step 11 (BR3.11; boards WebBotNovo and WebRealModo): the option card, only in apps/web. */
function renderGroup(onChange = jest.fn(), checked = 'auto') {
  render(
    <fieldset>
      <legend>Como o bot escolhe os tokens</legend>
      <OptionCard
        name="kind"
        value="auto"
        title="Descoberta automática"
        description="O bot procura os tokens sozinho."
        checked={checked === 'auto'}
        onChange={() => onChange('auto')}
        data-testid="kind-auto"
        cardTestId="card-auto"
      />
      <OptionCard
        name="kind"
        value="list"
        title="Escolher tokens"
        checked={checked === 'list'}
        onChange={() => onChange('list')}
      />
    </fieldset>,
  );
  return onChange;
}

describe('OptionCard', () => {
  it('is a native radio named by its title, focusable and driven by check()', () => {
    const onChange = renderGroup();

    const list = screen.getByRole('radio', { name: /Escolher tokens/ });
    list.focus();
    expect(list).toHaveFocus();
    fireEvent.click(list);

    expect(onChange).toHaveBeenCalledWith('list');
  });

  it('keeps the data-testid of the input and gives one to the card', () => {
    renderGroup();

    expect(screen.getByTestId('kind-auto')).toBe(
      screen.getByRole('radio', { name: /Descoberta automática/ }),
    );
    expect(screen.getByTestId('card-auto').tagName).toBe('LABEL');
  });

  it('shows the title and the description, which the radio also reads', () => {
    renderGroup();

    expect(screen.getByText('O bot procura os tokens sozinho.')).toBeInTheDocument();
    expect(screen.getByRole('radio', { name: /O bot procura os tokens sozinho/ })).toBeChecked();
  });

  it('marks the chosen card by the checked input, with the border of the accent and the selected background', () => {
    renderGroup(jest.fn(), 'list');

    const card = screen.getByRole('radio', { name: /Escolher tokens/ }).closest('label');
    expect(card).toHaveClass(
      'has-[input:checked]:border-primary',
      'has-[input:checked]:bg-option-selected',
    );
    expect(card).toHaveClass('rounded-option', 'border-border', 'p-4');
    expect(screen.getByRole('radio', { name: /Escolher tokens/ })).toBeChecked();
    expect(screen.getByRole('radio', { name: /Descoberta automática/ })).not.toBeChecked();
  });

  it('can be a checkbox and can be disabled', () => {
    render(<OptionCard type="checkbox" title="Aceito" disabled readOnly checked={false} />);

    expect(screen.getByRole('checkbox', { name: 'Aceito' })).toBeDisabled();
  });

  it('renders no style attribute', () => {
    const { container } = render(<OptionCard name="x" title="Simulado" description="US$" />);

    expect(container.querySelector('[style]')).toBeNull();
  });
});
