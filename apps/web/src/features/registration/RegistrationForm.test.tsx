import { useState } from 'react';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {
  NO_VALUES,
  type RegistrationErrors,
  type RegistrationValues,
} from '@/features/registration/checks';
import countries from '@/features/registration/countries.json';
import { registrationMessages } from '@/features/registration/messages';
import { RegistrationForm } from '@/features/registration/RegistrationForm';
import { PERSON, testCpf } from '@/features/registration/test-support';

const fields = registrationMessages.fields;

function Page({
  initial = NO_VALUES,
  refused = null,
  busy = false,
  onSubmit = jest.fn(),
  onValues,
}: {
  initial?: RegistrationValues;
  refused?: RegistrationErrors | null;
  busy?: boolean;
  onSubmit?: jest.Mock;
  onValues?: (values: RegistrationValues) => void;
}) {
  const [values, setValues] = useState(initial);
  return (
    <RegistrationForm
      values={values}
      refused={refused}
      busy={busy}
      onChange={(next) => {
        setValues(next);
        onValues?.(next);
      }}
      onSubmit={onSubmit}
    />
  );
}

/** 261229-cadastro-usuario U1 (BR7.2 to BR7.5; SD-8; boards CadastroConvite, CadastroFora and CadastroErros). */
describe('RegistrationForm', () => {
  it.each([
    ['fullName', 'textbox'],
    ['email', 'textbox'],
    ['country', 'combobox'],
    ['birthDate', 'textbox'],
    ['cpf', 'textbox'],
  ] as const)('the field %s has a visible label and says what it is for', (field, role) => {
    render(<Page />);

    expect(screen.getByText(fields[field].label)).toBeVisible();
    expect(screen.getByRole(role, { name: fields[field].label })).toHaveAccessibleDescription(
      fields[field].help,
    );
  });

  it('starts in Brazil, with every country of the list and the CPF asked', () => {
    render(<Page />);

    const country = screen.getByLabelText<HTMLSelectElement>(fields.country.label);
    expect(country).toHaveDisplayValue('Brasil');
    expect(country.options).toHaveLength(countries.length);
    expect(screen.getByLabelText(fields.cpf.label)).toBeInTheDocument();
  });

  it('asks the browser not to complete nor keep any field', () => {
    render(<Page />);

    for (const { label } of Object.values(fields)) {
      expect(screen.getByLabelText(label)).toHaveAttribute('autocomplete', 'off');
    }
    expect(screen.getByTestId('registration-form')).not.toHaveAttribute('action');
  });

  it('drops the CPF when the country changes and asks for it again, empty, when it comes back', async () => {
    const onValues = jest.fn();
    render(<Page initial={PERSON} onValues={onValues} />);

    await userEvent.selectOptions(screen.getByLabelText(fields.country.label), 'PT');
    expect(screen.queryByLabelText(fields.cpf.label)).toBeNull();
    expect(onValues).toHaveBeenLastCalledWith({ ...PERSON, country: 'PT', cpf: '' });

    await userEvent.selectOptions(screen.getByLabelText(fields.country.label), 'BR');
    expect(screen.getByLabelText(fields.cpf.label)).toHaveValue('');
  });

  it('checks a field when the person leaves it, and an empty one only at the button', async () => {
    render(<Page />);

    await userEvent.click(screen.getByLabelText(fields.fullName.label));
    await userEvent.tab();
    expect(screen.getByLabelText(fields.fullName.label)).not.toHaveAttribute('aria-invalid');

    await userEvent.type(screen.getByLabelText(fields.birthDate.label), '31/02/1990');
    await userEvent.tab();
    const birthDate = screen.getByLabelText(fields.birthDate.label);
    expect(birthDate).toHaveAttribute('aria-invalid', 'true');
    expect(birthDate).toHaveAccessibleDescription(
      `${fields.birthDate.help} ${fields.birthDate.error}`,
    );
    expect(screen.queryByTestId('registration-summary')).toBeNull();
  });

  it('with errors: does not send, says how many, keeps what was typed and focuses the first wrong field', async () => {
    const onSubmit = jest.fn();
    render(<Page initial={{ ...PERSON, email: 'pessoa', cpf: '123' }} onSubmit={onSubmit} />);

    await userEvent.click(screen.getByTestId('registration-submit'));

    expect(onSubmit).not.toHaveBeenCalled();
    expect(screen.getByRole('alert')).toHaveTextContent('Confira 2 campos.');
    const email = screen.getByLabelText(fields.email.label);
    expect(email).toHaveFocus();
    expect(email).toHaveValue('pessoa');
    expect(screen.getByLabelText(fields.cpf.label)).toHaveValue('123');
    expect(screen.getByTestId('registration-cpf-error')).toHaveTextContent(fields.cpf.error);
    expect(screen.getByTestId('registration-form')).not.toHaveTextContent('123');
  });

  it('counts one field in the singular and clears the summary when it is corrected', async () => {
    render(<Page initial={{ ...PERSON, fullName: 'Pessoa' }} />);

    await userEvent.click(screen.getByTestId('registration-submit'));
    expect(screen.getByTestId('registration-summary')).toHaveTextContent('Confira 1 campo.');
    await userEvent.type(screen.getByLabelText(fields.fullName.label), ' Teste');

    expect(screen.queryByTestId('registration-summary')).toBeNull();
    expect(screen.queryByTestId('registration-full-name-error')).toBeNull();
  });

  it('shows the fields the server refused, with the text of the invitation for the e-mail', () => {
    render(<Page initial={PERSON} refused={{ email: 'mismatch' }} />);

    expect(screen.getByTestId('registration-email-error')).toHaveTextContent(fields.email.mismatch);
    expect(screen.getByLabelText(fields.email.label)).toHaveFocus();
    expect(screen.getByLabelText(fields.email.label)).toHaveValue(PERSON.email);
  });

  it('sends the registration by the keyboard, with the CPF only for Brazil', async () => {
    const onSubmit = jest.fn();
    const cpf = testCpf(3);
    render(<Page onSubmit={onSubmit} />);

    await userEvent.tab();
    await userEvent.keyboard(PERSON.fullName);
    await userEvent.tab();
    await userEvent.keyboard(PERSON.email);
    await userEvent.tab();
    await userEvent.tab();
    await userEvent.keyboard('31121990');
    await userEvent.tab();
    await userEvent.keyboard(`${cpf}{Enter}`);

    expect(onSubmit).toHaveBeenCalledWith({
      fullName: PERSON.fullName,
      email: PERSON.email,
      country: 'BR',
      birthDate: '1990-12-31',
      cpf,
    });
  });

  it('while the check runs says so, keeps the button in place and ignores a second press', async () => {
    const onSubmit = jest.fn();
    render(<Page initial={PERSON} busy onSubmit={onSubmit} />);

    expect(screen.getByRole('status')).toHaveTextContent(registrationMessages.checking);
    const button = screen.getByTestId('registration-submit');
    expect(button).toHaveAttribute('aria-disabled', 'true');
    screen.getByTestId<HTMLFormElement>('registration-form').requestSubmit();

    expect(onSubmit).not.toHaveBeenCalled();
  });

  it('opens the privacy policy in another tab', () => {
    render(<Page />);

    const link = screen.getByTestId('registration-privacy-link');
    expect(link).toHaveAttribute('href', '/privacidade');
    expect(link).toHaveAttribute('target', '_blank');
    expect(link).toHaveAttribute('rel', 'noopener noreferrer');
  });

  it('leaves nothing in the storage, in a cookie, in the address nor in the console', async () => {
    const calls = (['log', 'info', 'warn', 'error', 'debug'] as const).map((method) =>
      jest.spyOn(console, method).mockImplementation(() => undefined),
    );
    const address = window.location.href;
    render(<Page initial={{ ...PERSON, email: 'pessoa' }} />);

    await userEvent.click(screen.getByTestId('registration-submit'));
    await userEvent.type(screen.getByLabelText(fields.email.label), '@example.test');
    await userEvent.click(screen.getByTestId('registration-submit'));

    expect(window.localStorage).toHaveLength(0);
    expect(window.sessionStorage).toHaveLength(0);
    expect(document.cookie).toBe('');
    expect(window.location.href).toBe(address);
    for (const call of calls) {
      expect(call).not.toHaveBeenCalled();
    }
  });

  it('the list of countries has a name for each code, without repetition', () => {
    expect(new Set(countries.map((country) => country.code)).size).toBe(countries.length);
    expect(countries.every((country) => /^[A-Z]{2}$/.test(country.code) && country.name)).toBe(
      true,
    );
  });
});
