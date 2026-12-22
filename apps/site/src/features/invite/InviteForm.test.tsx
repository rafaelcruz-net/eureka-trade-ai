import { act, fireEvent, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderToString } from 'react-dom/server';
import type { components } from '../../../../web/src/lib/api/schema';
import { InviteForm } from '@/features/invite/InviteForm';
import { SEND_TIMEOUT_MS } from '@/features/invite/send-invite';
import { messages } from '@/lib/i18n/messages';

/**
 * 261221-site-comercial U1 (F2, BR4.4 to BR4.9; NFR8.2, NFR8.3): the states of the form, the focus and the announcement
 * of each one, one send at a time, the 10 seconds, a new key per send and the e-mail that stays after a failure.
 */
const API = 'http://localhost:8080';
const text = messages.invite;

type Answer = { status: number } | Error | 'never';
let answers: Answer[];
let fetchMock: jest.Mock;

beforeEach(() => {
  answers = [];
  fetchMock = jest.fn((_url: string, init: RequestInit) => {
    const answer = answers.shift() ?? { status: 202 };
    if (answer === 'never') {
      return new Promise((_resolve, reject) => {
        init.signal?.addEventListener('abort', () => reject(new DOMException('', 'AbortError')));
      });
    }
    return answer instanceof Error ? Promise.reject(answer) : Promise.resolve(answer);
  });
  Object.defineProperty(globalThis, 'fetch', { value: fetchMock, configurable: true });
});

afterEach(() => {
  jest.useRealTimers();
});

const field = () => screen.getByTestId<HTMLInputElement>('invite-email');
const button = () => screen.getByTestId<HTMLButtonElement>('invite-submit');

async function send(email: string) {
  fireEvent.change(field(), { target: { value: email } });
  await act(async () => {
    fireEvent.submit(screen.getByTestId('invite-form'));
  });
}

const callOf = (index: number) => {
  const [url, init] = fetchMock.mock.calls[index] as [string, RequestInit];
  return { url, init, headers: init.headers as Record<string, string> };
};

describe('the generated form, before the script', () => {
  it('has the field and the button disabled and the notice hidden by CSS', () => {
    const host = document.createElement('div');
    host.innerHTML = renderToString(<InviteForm apiOrigin={API} />);
    expect(host.querySelector('input')).toBeDisabled();
    expect(host.querySelector('button')).toBeDisabled();
    const notice = host.querySelector('[data-testid="invite-not-loaded"]');
    expect(notice).toHaveTextContent(text.notLoaded);
    expect(notice).toHaveClass('invisible', 'animate-form-not-loaded');
  });

  it('gives the field no name, so no browser could put the e-mail in an address', () => {
    expect(renderToString(<InviteForm apiOrigin={API} />)).not.toMatch(/<input[^>]*\sname=/);
  });
});

describe('the form after the script', () => {
  it('is on, empty, without the notice and without moving the focus', () => {
    render(<InviteForm apiOrigin={API} />);
    expect(field()).toBeEnabled();
    expect(button()).toBeEnabled();
    expect(button()).toHaveTextContent(text.submit);
    expect(screen.queryByTestId('invite-not-loaded')).not.toBeInTheDocument();
    expect(document.body).toHaveFocus();
  });

  it('has its names: the form, the visible label and the kind of the field', () => {
    render(<InviteForm apiOrigin={API} />);
    // U4 (R-01): `convite` is the block around the form (Page.test.tsx), never the form itself.
    expect(screen.getByRole('form', { name: text.formName })).not.toHaveAttribute('id');
    expect(screen.getByLabelText(text.label)).toBe(field());
    expect(field()).toHaveAttribute('type', 'email');
    expect(field()).toHaveAttribute('autocomplete', 'email');
    expect(field()).toHaveAttribute('inputmode', 'email');
  });
});

describe('an invalid e-mail (BR4.7)', () => {
  it('shows the error at the field, marks it, moves the focus and sends nothing', async () => {
    render(<InviteForm apiOrigin={API} />);
    await send('voce@exemplo');
    expect(screen.getByTestId('invite-email-error')).toHaveTextContent(text.invalidEmail);
    expect(field()).toHaveAttribute('aria-invalid', 'true');
    expect(field()).toHaveAccessibleDescription(text.invalidEmail);
    expect(field()).toHaveFocus();
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('announces the error in a region that was already on the page, sent with Enter in the field', async () => {
    const user = userEvent.setup();
    render(<InviteForm apiOrigin={API} />);
    const region = screen.getByRole('status');
    expect(region).toBeEmptyDOMElement();
    expect(region).toHaveClass('sr-only');

    await user.type(field(), 'voce@exemplo');
    expect(field()).toHaveFocus();
    expect(region).toBeEmptyDOMElement();
    await user.keyboard('{Enter}');

    expect(screen.getByRole('status')).toBe(region);
    expect(region).toHaveTextContent(text.invalidEmail);
    expect(region).toContainElement(screen.getByTestId('invite-email-error'));
    expect(region).not.toHaveClass('sr-only');
    expect(field()).toHaveFocus();
    expect(field()).toHaveAccessibleDescription(text.invalidEmail);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('announces the error again when the next send is also invalid', async () => {
    const user = userEvent.setup();
    render(<InviteForm apiOrigin={API} />);
    const region = screen.getByRole('status');
    await user.type(field(), 'voce{Enter}');
    const first = screen.getByTestId('invite-email-error');
    await user.type(field(), '@exemplo');
    expect(screen.getByTestId('invite-email-error')).toBe(first);
    await user.keyboard('{Enter}');
    const second = screen.getByTestId('invite-email-error');
    expect(second).not.toBe(first);
    expect(region).toContainElement(second);
    expect(region).toHaveTextContent(text.invalidEmail);
  });

  it('keeps the error while the person types and drops it when a send passes', async () => {
    render(<InviteForm apiOrigin={API} />);
    await send('voce@exemplo');
    fireEvent.change(field(), { target: { value: 'voce@example.com' } });
    expect(screen.getByTestId('invite-email-error')).toBeInTheDocument();
    answers = ['never'];
    await send('voce@example.com');
    expect(screen.queryByTestId('invite-email-error')).not.toBeInTheDocument();
    expect(field()).toHaveAttribute('aria-invalid', 'false');
  });
});

describe('a send', () => {
  it('goes to the route of the contract, normalized, without cookies and with a key', async () => {
    render(<InviteForm apiOrigin={API} />);
    await send('  Voce@Example.COM ');
    const { url, init, headers } = callOf(0);
    const body: components['schemas']['InviteRequestBody'] = { email: 'voce@example.com' };
    expect(url).toBe(`${API}/api/v1/waitlist/requests`);
    expect(init.method).toBe('POST');
    expect(init.credentials).toBe('omit');
    expect(JSON.parse(init.body as string)).toEqual(body);
    expect(headers['Content-Type']).toBe('application/json');
    expect(headers['Idempotency-Key']).toMatch(/^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/);
  });

  it('says "Enviando…", with the field read only, and ignores another send (BR4.4)', async () => {
    answers = ['never'];
    render(<InviteForm apiOrigin={API} />);
    await send('voce@example.com');
    expect(button()).toHaveTextContent(text.sending);
    expect(button()).toBeDisabled();
    expect(field()).toHaveAttribute('readonly');
    await act(async () => {
      fireEvent.submit(screen.getByTestId('invite-form'));
    });
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('with 202 the message takes the place of the form, is announced and has the focus', async () => {
    render(<InviteForm apiOrigin={API} />);
    await send('voce@example.com');
    const message = screen.getByRole('status');
    expect(message).toHaveTextContent(text.received);
    expect(message).toHaveFocus();
    expect(screen.queryByTestId('invite-form')).not.toBeInTheDocument();
  });

  it.each<[string, Answer]>([
    ['the limit', { status: 429 }],
    ['the route off', { status: 404 }],
    ['a refusal', { status: 400 }],
    ['a failure of the api', { status: 503 }],
    ['an unexpected success', { status: 200 }],
    ['no network', new TypeError('Failed to fetch')],
  ])('%s shows the failure, keeps the e-mail and moves the focus to the button', async (_, a) => {
    answers = [a];
    render(<InviteForm apiOrigin={API} />);
    await send('voce@example.com');
    expect(screen.getByRole('status')).toHaveTextContent(text.failed);
    expect(field()).toHaveValue('voce@example.com');
    expect(field()).not.toHaveAttribute('readonly');
    expect(button()).toHaveFocus();
    expect(button()).toHaveAccessibleDescription(text.failed);
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('puts the failure above the button', async () => {
    answers = [{ status: 429 }];
    render(<InviteForm apiOrigin={API} />);
    await send('voce@example.com');
    const failure = screen.getByTestId('invite-failure');
    expect(
      failure.compareDocumentPosition(button()) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
    expect(button()).toHaveClass('min-[480px]:col-span-full');
  });

  it('ends as a failure 10 seconds after no answer, and not before', async () => {
    jest.useFakeTimers();
    answers = ['never'];
    render(<InviteForm apiOrigin={API} />);
    await send('voce@example.com');
    await act(async () => {
      await jest.advanceTimersByTimeAsync(SEND_TIMEOUT_MS - 1);
    });
    expect(button()).toHaveTextContent(text.sending);
    await act(async () => {
      await jest.advanceTimersByTimeAsync(1);
    });
    expect(SEND_TIMEOUT_MS).toBe(10_000);
    expect(screen.getByTestId('invite-failure')).toBeInTheDocument();
  });

  it('a new try has a new key, and the old failure goes away with the received message', async () => {
    answers = [{ status: 503 }, { status: 202 }];
    render(<InviteForm apiOrigin={API} />);
    await send('voce@example.com');
    await send('voce@example.com');
    expect(callOf(0).headers['Idempotency-Key']).not.toBe(callOf(1).headers['Idempotency-Key']);
    expect(screen.getByRole('status')).toHaveTextContent(text.received);
    expect(screen.queryByTestId('invite-failure')).not.toBeInTheDocument();
  });

  it('an invalid e-mail after a failure shows only the error of the field', async () => {
    answers = [{ status: 503 }];
    render(<InviteForm apiOrigin={API} />);
    await send('voce@example.com');
    await send('voce');
    expect(screen.queryByTestId('invite-failure')).not.toBeInTheDocument();
    expect(screen.getByTestId('invite-email-error')).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('leaves nothing in the storage of the browser', async () => {
    window.localStorage.clear();
    render(<InviteForm apiOrigin={API} />);
    await send('voce@example.com');
    expect(window.localStorage).toHaveLength(0);
    expect(window.sessionStorage).toHaveLength(0);
    expect(document.cookie).toBe('');
  });
});
