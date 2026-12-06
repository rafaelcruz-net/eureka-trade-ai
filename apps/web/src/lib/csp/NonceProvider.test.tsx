import { render, screen } from '@testing-library/react';
import { renderToString } from 'react-dom/server';
import { setNonce } from 'get-nonce';
import { NonceProvider, useNonce } from '@/lib/csp/NonceProvider';

jest.mock('get-nonce', () => ({ setNonce: jest.fn(), getNonce: jest.fn() }));

const mockedSetNonce = setNonce as jest.MockedFunction<typeof setNonce>;

function ShowNonce() {
  return <span data-testid="nonce">{useNonce() ?? 'none'}</span>;
}

/**
 * 261206-frontend-redesign U1 (C5; BR1.19; NFR3.2, NFR3.3; AC1.5.2): the nonce of the request reaches the Radix scroll
 * lock through get-nonce, registered once in the browser and never while the server renders; a missing nonce does
 * nothing.
 */
describe('NonceProvider', () => {
  beforeEach(() => mockedSetNonce.mockClear());

  it('registers the nonce once in get-nonce', () => {
    render(
      <NonceProvider nonce="abc123">
        <ShowNonce />
      </NonceProvider>,
    );

    expect(mockedSetNonce).toHaveBeenCalledTimes(1);
    expect(mockedSetNonce).toHaveBeenCalledWith('abc123');
  });

  it('offers the nonce through useNonce()', () => {
    render(
      <NonceProvider nonce="abc123">
        <ShowNonce />
      </NonceProvider>,
    );

    expect(screen.getByTestId('nonce')).toHaveTextContent('abc123');
  });

  it('does nothing without a nonce and useNonce() gives undefined', () => {
    render(
      <NonceProvider nonce={null}>
        <ShowNonce />
      </NonceProvider>,
    );

    expect(mockedSetNonce).not.toHaveBeenCalled();
    expect(screen.getByTestId('nonce')).toHaveTextContent('none');
  });

  it('never registers the nonce while the server renders', () => {
    const html = renderToString(
      <NonceProvider nonce="server-nonce">
        <ShowNonce />
      </NonceProvider>,
    );

    expect(mockedSetNonce).not.toHaveBeenCalled();
    expect(html).toContain('server-nonce');
  });

  it('does not register again when the tree renders again with the same nonce', () => {
    const { rerender } = render(
      <NonceProvider nonce="abc123">
        <ShowNonce />
      </NonceProvider>,
    );
    rerender(
      <NonceProvider nonce="abc123">
        <ShowNonce />
      </NonceProvider>,
    );

    expect(mockedSetNonce).toHaveBeenCalledTimes(1);
  });

  it('useNonce() outside the provider gives undefined', () => {
    render(<ShowNonce />);

    expect(screen.getByTestId('nonce')).toHaveTextContent('none');
  });
});
