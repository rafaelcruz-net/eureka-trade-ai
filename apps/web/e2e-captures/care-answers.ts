import type { Page, Route } from '@playwright/test';
import type { Registration } from '../src/lib/api/guest-api';

/**
 * 261229-cadastro-usuario U6, Step 16 (NFR9.2; boards 12 to 16 and 18): the fixed answers of the captures of the
 * registration in the account and in "Usuários"; U7: and of the block of an account. They are given inside this browser only (page.route): nothing is
 * changed and no registration of the environment appears in a photo. The people are invented, the wallets are made-up
 * texts and the CPF exists only masked.
 */
const REGISTRATION: Registration = {
  fullName: 'Pessoa de Teste Um',
  email: 'pessoa.um@example.test',
  country: 'BR',
  birthDate: '1990-05-17',
  cpfMasked: '***.000.001-**',
  version: 1,
};

const NEWER: Registration = { ...REGISTRATION, email: 'pessoa.nova@example.test', version: 2 };

/** What the save of a form answers, always inside the browser. */
export type SaveAnswer = 'saved' | 'changed' | 'failed';

/** How the list of the users answers. */
export type ListAnswer = 'people' | 'nobody' | 'error';

const USER_ID = '0caa0000-0000-4000-8000-0000000000c1';
export const CARE_CORRECT_TESTID = `users-correct-${USER_ID}`;
export const CARE_BLOCK_TESTID = `users-block-${USER_ID}`;
export const CARE_UNBLOCK_TESTID = 'users-unblock-0caa0000-0000-4000-8000-0000000000c5';

function user(last: string, state: string, wallet: string, registration: object | null) {
  return {
    userId: `0caa0000-0000-4000-8000-0000000000c${last}`,
    walletAddress: wallet,
    createdAt: `2026-12-2${last}T12:00:00Z`,
    state,
    registration,
  };
}

const USERS = [
  user('1', 'ACTIVE', 'Tst1Capture1111111111111111111111111111aXYz', {
    fullName: REGISTRATION.fullName,
    email: REGISTRATION.email,
    country: 'BR',
    age: 36,
    cpfMasked: REGISTRATION.cpfMasked,
  }),
  user('2', 'ACTIVE', 'Tst2Capture1111111111111111111111111111bXYz', {
    fullName: 'Pessoa de Teste Dois',
    email: 'pessoa.dois@example.test',
    country: 'PT',
    age: 41,
    cpfMasked: null,
  }),
  user('3', 'REGISTRATION_PENDING', 'Tst3Capture1111111111111111111111111111cXYz', null),
  user('4', 'REGISTRATION_REFUSED', 'Tst4Capture1111111111111111111111111111dXYz', null),
  user('5', 'BLOCKED', 'Tst5Capture1111111111111111111111111111eXYz', {
    fullName: 'Pessoa de Teste Cinco',
    email: 'pessoa.cinco@example.test',
    country: 'BR',
    age: 29,
    cpfMasked: '***.000.005-**',
  }),
];

const json = (route: Route, status: number, body: unknown) =>
  route.fulfill({
    status,
    contentType: status < 400 ? 'application/json' : 'application/problem+json',
    body: JSON.stringify(body),
  });
const problem = (route: Route, status: number, code: string) =>
  json(route, status, { type: 'about:blank', status, code });

/**
 * The registration of one screen: the read, and the save with the given answer. After a refusal by a newer version the
 * next read brings the newer data, as the API does; the photo after it starts from the first version again.
 */
function registrationRoute(answer: SaveAnswer) {
  let changedSince = false;
  return async (route: Route): Promise<void> => {
    if (route.request().method() === 'GET') {
      await json(route, 200, changedSince ? NEWER : REGISTRATION);
      changedSince = false;
    } else if (answer === 'saved') {
      await route.fulfill({ status: 204 });
    } else if (answer === 'changed') {
      changedSince = true;
      await problem(route, 409, 'REGISTRATION_CHANGED');
    } else {
      await problem(route, 500, 'INTERNAL_ERROR');
    }
  };
}

/**
 * The list and the block of an account. After a block the screen reads that one row again, which comes blocked once; the
 * photo after it starts from the first list again. The unblock is never confirmed by a capture.
 */
function usersRoutes(answer: ListAnswer) {
  let blocked: string | null = null;
  return {
    list: async (route: Route): Promise<void> => {
      if (answer === 'error') {
        await problem(route, 500, 'INTERNAL_ERROR');
        return;
      }
      const items = USERS.map((row) =>
        row.userId === blocked ? { ...row, state: 'BLOCKED' } : row,
      );
      blocked = null;
      await json(route, 200, { items: answer === 'people' ? items : [], nextCursor: null });
    },
    block: async (route: Route): Promise<void> => {
      blocked = new URL(route.request().url()).pathname.split('/').at(-2) ?? null;
      await route.fulfill({ status: 204 });
    },
  };
}

/** Runs the captures of the account with these answers; the save never leaves the browser. */
export async function withAccountAnswers(
  page: Page,
  save: SaveAnswer,
  captures: () => Promise<void>,
): Promise<void> {
  await withRoutes(page, [['**/api/v1/registration', registrationRoute(save)]], captures);
}

/** Runs the captures of "Usuários" with these answers; the search, the correction and the block never leave the browser. */
export async function withUsersAnswers(
  page: Page,
  list: ListAnswer,
  save: SaveAnswer,
  captures: () => Promise<void>,
): Promise<void> {
  const users = usersRoutes(list);
  await withRoutes(
    page,
    [
      ['**/api/v1/admin/users/search', users.list],
      ['**/api/v1/admin/users/*/block', users.block],
      ['**/api/v1/admin/users/*/registration', registrationRoute(save)],
    ],
    captures,
  );
}

async function withRoutes(
  page: Page,
  routes: Array<[string, (route: Route) => Promise<void>]>,
  captures: () => Promise<void>,
): Promise<void> {
  for (const [url, handler] of routes) {
    await page.route(url, handler);
  }
  try {
    await captures();
  } finally {
    for (const [url, handler] of routes) {
      await page.unroute(url, handler);
    }
  }
}
