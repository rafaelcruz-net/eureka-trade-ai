import { act, fireEvent, screen } from '@testing-library/react';
import type { Root } from 'react-dom/client';
import { activate } from '@/activate';
import { messages } from '@/lib/i18n/messages';
import { renderPage } from '@/prerender';

/**
 * 261221-site-comercial U1 (F1, BR4.1, BR4.8 to BR4.12): the generated page and what the script of the site turns on in
 * it. The page is the text the build writes, so the hydration is the one of the browser.
 */
const API = 'http://localhost:8080';
const APP = 'http://localhost:3000';
const html = renderPage({
  script: '/assets/site.js',
  styles: ['/assets/site.css'],
  fonts: ['/assets/a.woff2', '/assets/b.woff2'],
  icon: '/assets/icon.svg',
  apiOrigin: API,
  appOrigin: APP,
});
const parsed = () => new DOMParser().parseFromString(html, 'text/html');

describe('the generated page', () => {
  it('is in Portuguese, with one h1 and one main', () => {
    const page = parsed();
    expect(html.startsWith('<!doctype html><html lang="pt-BR">')).toBe(true);
    expect(page.querySelectorAll('h1')).toHaveLength(1);
    expect(page.querySelector('h1')?.textContent).toBe(messages.hero.title);
    expect(page.querySelectorAll('main')).toHaveLength(1);
    expect(page.title).toContain(messages.app.name);
  });

  it('runs the theme script before the stylesheet and has no other inline script nor style', () => {
    const page = parsed();
    const inline = [...page.querySelectorAll('script:not([src])')];
    expect(inline).toHaveLength(1);
    expect(html.indexOf('localStorage')).toBeLessThan(html.indexOf('rel="stylesheet"'));
    expect(page.querySelectorAll('style, [style]')).toHaveLength(0);
    expect(page.querySelectorAll('script[src]')).toHaveLength(1);
  });

  it('starts with "Pular para o conteúdo", which leads to the main', () => {
    const page = parsed();
    const first = page.querySelector('a, button, input');
    expect(first?.textContent).toBe(messages.app.skipToContent);
    const target = page.querySelector(first?.getAttribute('href') ?? 'none');
    expect(target?.tagName).toBe('MAIN');
    expect(target?.getAttribute('tabindex')).toBe('-1');
  });

  it('points "Entrar" and the policy to the app and "Pedir convite" to the form (BR4.8)', () => {
    const page = parsed();
    const href = (id: string) => page.querySelector(`[data-testid="${id}"]`)?.getAttribute('href');
    expect(href('site-sign-in')).toBe(`${APP}/entrar`);
    expect(href('site-privacy-link')).toBe(`${APP}/privacidade`);
    expect(href('site-ask-invite')).toBe('#convite');
    expect(page.getElementById('convite')?.tagName).toBe('FORM');
  });

  it('says what to do without JavaScript and hides what needs it (BR4.9)', () => {
    const page = parsed();
    expect(page.querySelector('noscript')?.textContent).toContain(messages.invite.noScript);
    for (const island of page.querySelectorAll('[data-island]')) {
      expect(island.classList).toContain('noscript:hidden');
    }
  });

  it('keeps the sentences of the policy and of the risk beside the form', () => {
    const body = parsed().body.textContent;
    expect(body).toContain(
      'Usamos o seu e-mail só para mandar o convite. Veja a Política de privacidade.',
    );
    expect(body).toContain(messages.hero.risk);
  });

  it('gives a data-testid to every control', () => {
    const page = parsed();
    const without = [...page.querySelectorAll('a, button, input, form')].filter(
      (element) => !element.hasAttribute('data-testid'),
    );
    expect(without).toEqual([]);
  });
});

describe('the script of the site', () => {
  let roots: Root[] = [];
  let error: jest.SpyInstance;

  beforeEach(async () => {
    error = jest.spyOn(console, 'error').mockImplementation(() => undefined);
    document.body.innerHTML = parsed().body.innerHTML;
    await act(async () => {
      roots = activate();
    });
  });

  afterEach(() => {
    act(() => roots.forEach((root) => root.unmount()));
    error.mockRestore();
  });

  it('turns on the form and the theme button without a mismatch', () => {
    expect(error).not.toHaveBeenCalled();
    expect(screen.getByTestId('invite-email')).toBeEnabled();
    expect(screen.getByTestId('invite-submit')).toBeEnabled();
    expect(screen.getByTestId('theme-toggle')).toBeEnabled();
  });

  it('"Pedir convite" of the header moves the focus to the field', () => {
    fireEvent.click(screen.getByTestId('site-ask-invite'));
    expect(screen.getByTestId('invite-email')).toHaveFocus();
  });

  it('and to the received message after the request (BR4.8)', async () => {
    Object.defineProperty(globalThis, 'fetch', {
      value: jest.fn().mockResolvedValue({ status: 202 }),
      configurable: true,
    });
    fireEvent.change(screen.getByTestId('invite-email'), { target: { value: 'a@example.com' } });
    await act(async () => {
      fireEvent.submit(screen.getByTestId('invite-form'));
    });
    screen.getByTestId('theme-toggle').focus();
    fireEvent.click(screen.getByTestId('site-ask-invite'));
    expect(screen.getByRole('status')).toHaveFocus();
  });

  it('fails loudly on a page without its places', () => {
    const body = document.body.innerHTML;
    document.body.innerHTML = '<p></p>';
    expect(() => activate()).toThrow('The page has no');
    document.body.innerHTML = '<div data-island="invite-form"></div>';
    expect(() => activate()).toThrow('no origin of the api');
    document.body.innerHTML = body;
  });
});
