import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { botMessages } from '@/features/bots/messages';
import { SelectionKindField } from '@/features/bots/SelectionKindField';

const text = botMessages.discovery;

/** 261213-canvas-fidelity U3 (BR2.4, BR2.5, BR2.7; WebBotNovo): the group "Como o bot escolhe os tokens". */
describe('SelectionKindField', () => {
  it('is a fieldset with its legend', () => {
    render(<SelectionKindField value="DISCOVERY" onChange={jest.fn()} idPrefix="bot-create" />);

    const group = screen.getByRole('group', { name: text.kindLegend });
    expect(group.tagName).toBe('FIELDSET');
  });

  it('shows the three options in the order of the canvas, with their descriptions', () => {
    render(<SelectionKindField value="DISCOVERY" onChange={jest.fn()} idPrefix="bot-create" />);

    expect(screen.getAllByRole('radio').map((radio) => radio.getAttribute('value'))).toEqual([
      'DISCOVERY',
      'TOKENS',
      'CUSTOM_RULES',
    ]);
    expect(screen.getByRole('radio', { name: 'Meus filtros' })).toHaveAccessibleDescription(
      'O bot procura tokens com as regras que você definir.',
    );
    expect(
      screen.getByRole('radio', { name: 'Descoberta automática' }),
    ).toHaveAccessibleDescription('O bot procura os tokens sozinho, com o filtro padrão.');
  });

  it.each(['bot-create', 'wizard'])('names the ids and test ids with the prefix %s', (prefix) => {
    render(<SelectionKindField value="TOKENS" onChange={jest.fn()} idPrefix={prefix} />);

    for (const kind of ['DISCOVERY', 'TOKENS', 'CUSTOM_RULES']) {
      const radio = screen.getByTestId(`${prefix}-kind-${kind}`);
      expect(radio).toHaveAttribute('id', `${prefix}-kind-${kind}`);
    }
  });

  it('calls onChange with the kind of the option chosen', async () => {
    const onChange = jest.fn();
    render(<SelectionKindField value="DISCOVERY" onChange={onChange} idPrefix="wizard" />);

    await userEvent.click(screen.getByRole('radio', { name: 'Escolher tokens' }));

    expect(onChange).toHaveBeenCalledWith('TOKENS');
  });

  it('keeps native radios, the checked one given by the value', () => {
    render(<SelectionKindField value="CUSTOM_RULES" onChange={jest.fn()} idPrefix="wizard" />);

    const checked = screen.getByTestId('wizard-kind-CUSTOM_RULES');
    expect(checked.tagName).toBe('INPUT');
    expect(checked).toHaveAttribute('type', 'radio');
    expect(checked).toBeChecked();
    expect(screen.getByTestId('wizard-kind-DISCOVERY')).not.toBeChecked();
  });

  it('keeps the discovery visible but disabled, with the reason, when it is unavailable', () => {
    render(
      <SelectionKindField
        value="TOKENS"
        onChange={jest.fn()}
        idPrefix="wizard"
        discoveryAvailable={false}
      />,
    );

    const discovery = screen.getByTestId('wizard-kind-DISCOVERY');
    expect(discovery).toBeDisabled();
    expect(discovery).toHaveAccessibleDescription(text.realUnavailable);
  });

  it('carries no style attribute', () => {
    const { container } = render(
      <SelectionKindField value="DISCOVERY" onChange={jest.fn()} idPrefix="wizard" />,
    );

    expect(container.querySelector('[style]')).toBeNull();
  });
});
