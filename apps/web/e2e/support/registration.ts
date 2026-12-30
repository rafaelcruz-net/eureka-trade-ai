import { expect, type Page } from '@playwright/test';

/**
 * 261229-cadastro-usuario U1 (BR8.1, BR8.2): what the specs that enter by an invitation type in the form "Seu
 * cadastro". The environment of scripts/verify.sh runs with the registration on, and every seeded invitation is tied
 * to the e-mail of SMOKE_INVITE_EMAIL. Invented people only.
 */
export interface RegistrationPerson {
  fullName: string;
  email: string;
  country: string;
  /** DD/MM/YYYY, as the person types it. */
  birthDate: string;
  /** Only for Brazil. */
  cpf?: string;
}

export function inviteEmail(): string {
  return process.env.SMOKE_INVITE_EMAIL || 'convite@example.test';
}

/** Someone who lives in Portugal, without a CPF: the person of every spec that is not about the registration. */
export function personInPortugal(): RegistrationPerson {
  return {
    fullName: 'Pessoa de Teste',
    email: inviteEmail(),
    country: 'PT',
    birthDate: '17/05/1990',
  };
}

export async function fillRegistration(page: Page, person: RegistrationPerson): Promise<void> {
  await expect(page.getByTestId('registration-form')).toBeVisible();
  await page.getByTestId('registration-full-name').fill(person.fullName);
  await page.getByTestId('registration-email').fill(person.email);
  await page.getByTestId('registration-country').selectOption(person.country);
  await page.getByTestId('registration-birth-date').fill(person.birthDate);
  if (person.cpf === undefined) {
    await expect(page.getByTestId('registration-cpf')).toHaveCount(0);
  } else {
    await page.getByTestId('registration-cpf').fill(person.cpf);
  }
}

/** Fills the form, sends it to the check and waits for the step of the acceptances and the wallet. */
export async function passRegistration(page: Page, person = personInPortugal()): Promise<void> {
  await fillRegistration(page, person);
  await page.getByTestId('registration-submit').click();
  await expect(page.getByTestId('invite-consent-intro')).toBeVisible();
}
