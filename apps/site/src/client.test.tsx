import { act, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { Root } from 'react-dom/client';
import { activate } from '@/activate';
import { messages } from '@/lib/i18n/messages';
import { renderPage } from '@/prerender';

/**
 * 261221-site-comercial U6 (US5.1; BR3.1 to BR3.3; SD-8, RD-1): the script of the page, run from its entry as the
 * browser does, on the text the build writes.
 */
const API = 'http://localhost:8080';
const VISITS = `${API}/api/v1/site/visits`;
const body = new DOMParser().parseFromString(
  renderPage({
    script: '/assets/site.js',
    styles: ['/assets/site.css'],
    fonts: ['/assets/a.woff2', '/assets/b.woff2'],
    icon: '/assets/icon.svg',
    apiOrigin: API,
    appOrigin: 'http://localhost:3000',
  }),
  'text/html',
).body.innerHTML;

jest.mock('@/app/globals.css', () => ({}));

const fetchMock = jest.fn<Promise<unknown>, [string, RequestInit]>();
const visits = () => fetchMock.mock.calls.filter(([url]) => url === VISITS);
let roots: Root[] = [];
let logs: jest.SpyInstance[];

/** One opening of the page: the document and a fresh run of the entry of the browser build. */
async function openPage(turnOn: () => Root[] = activate) {
  document.body.innerHTML = body;
  await act(async () => {
    await jest.isolateModulesAsync(async () => {
      // The real activation, from the React of this test; its roots are kept to be closed at the end.
      jest.doMock('@/activate', () => ({
        activate: () => {
          roots = turnOn();
        },
      }));
      await import('@/client');
    });
  });
}

function prerendering(value: boolean) {
  Object.defineProperty(document, 'prerendering', { configurable: true, value });
}

async function theFormStillWorks() {
  await userEvent.type(screen.getByTestId('invite-email'), 'voce@example.com');
  await userEvent.click(screen.getByTestId('invite-submit'));
  expect(await screen.findByText(messages.invite.received)).toBeInTheDocument();
}

beforeEach(() => {
  fetchMock.mockReset().mockImplementation(async (url) => ({ status: url === VISITS ? 204 : 202 }));
  Object.defineProperty(globalThis, 'fetch', { configurable: true, value: fetchMock });
  logs = (['error', 'warn', 'log', 'info'] as const).map((level) =>
    jest.spyOn(console, level).mockImplementation(() => undefined),
  );
});

afterEach(() => {
  jest.useRealTimers();
  act(() => roots.forEach((root) => root.unmount()));
  roots = [];
  prerendering(false);
  logs.forEach((log) => log.mockRestore());
});

describe('the count of the visit', () => {
  it('is one call for each opening, with a new key and nothing about the person', async () => {
    await openPage();
    act(() => roots.forEach((root) => root.unmount()));
    await openPage();

    expect(visits()).toHaveLength(2);
    const keys = visits().map(([, { headers, signal, ...rest }]) => {
      expect(rest).toEqual({
        method: 'POST',
        cache: 'no-store',
        credentials: 'omit',
        redirect: 'error',
        referrerPolicy: 'no-referrer',
      });
      expect(signal).toBeInstanceOf(AbortSignal);
      expect(Object.keys(headers!)).toEqual(['Idempotency-Key']);
      return (headers as Record<string, string>)['Idempotency-Key'];
    });
    expect(new Set(keys).size).toBe(2);
    for (const key of keys) {
      expect(key).toMatch(/^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/);
    }
  });

  it('stores nothing in the browser', async () => {
    await openPage();

    expect(document.cookie).toBe('');
    expect(localStorage).toHaveLength(0);
    expect(sessionStorage).toHaveLength(0);
  });

  it('waits for a page the browser prepared ahead to be shown', async () => {
    prerendering(true);
    await openPage();
    expect(visits()).toHaveLength(0);
    expect(screen.getByTestId('invite-submit')).toBeEnabled();

    prerendering(false);
    await act(async () => {
      document.dispatchEvent(new Event('prerenderingchange'));
    });
    await act(async () => {
      document.dispatchEvent(new Event('prerenderingchange'));
    });

    expect(visits()).toHaveLength(1);
  });

  it('does not count again when the person comes back to a page the browser kept ready', async () => {
    await openPage();

    await act(async () => {
      window.dispatchEvent(new Event('pagehide'));
      window.dispatchEvent(new Event('pageshow'));
    });

    expect(visits()).toHaveLength(1);
  });

  it.each([
    ['a refusal', async () => ({ status: 429 })],
    ['no network', () => Promise.reject(new TypeError('Failed to fetch'))],
    [
      'a call that cannot start',
      () => {
        throw new Error('blocked');
      },
    ],
  ])('is silent after %s, never calls again and the form works', async (_name, answer) => {
    fetchMock.mockImplementation((url) =>
      url === VISITS ? (answer() as Promise<unknown>) : Promise.resolve({ status: 202 }),
    );

    await openPage();
    await theFormStillWorks();

    expect(visits()).toHaveLength(1);
    logs.forEach((log) => expect(log).not.toHaveBeenCalled());
  });

  it('gives up after 10 seconds without an answer, in silence', async () => {
    jest.useFakeTimers();
    fetchMock.mockImplementation(
      (_url, { signal }) =>
        new Promise((_resolve, reject) => {
          signal!.addEventListener('abort', () => reject(new DOMException('', 'AbortError')));
        }),
    );
    await openPage();
    const { signal } = visits()[0]![1];

    await jest.advanceTimersByTimeAsync(9_999);
    expect(signal!.aborted).toBe(false);
    await jest.advanceTimersByTimeAsync(1);
    expect(signal!.aborted).toBe(true);
    await jest.advanceTimersByTimeAsync(60_000);

    expect(visits()).toHaveLength(1);
    logs.forEach((log) => expect(log).not.toHaveBeenCalled());
  });

  it('happens even when the activation fails, and that failure still shows', async () => {
    await expect(
      openPage(() => {
        throw new Error('The page has no form');
      }),
    ).rejects.toThrow('The page has no form');

    expect(visits()).toHaveLength(1);
  });

  it('without the origin of the api makes no call', async () => {
    const { countVisit } = await import('@/features/visits/count-visit');
    document.body.innerHTML = '<main></main>';

    await countVisit();

    expect(fetchMock).not.toHaveBeenCalled();
  });
});
