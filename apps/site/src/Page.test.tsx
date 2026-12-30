import { act, fireEvent, screen } from '@testing-library/react';
import type { Root } from 'react-dom/client';
import { activate } from '@/activate';
import { messages } from '@/lib/i18n/messages';
import { renderPage } from '@/prerender';

/**
 * 261221-site-comercial U1 (F1, BR4.1, BR4.8 to BR4.12): the generated page and what the script of the site turns on in
 * it. The page is the text the build writes, so the hydration is the one of the browser. U4 (T1 to T11, F1 to F5): the
 * sections, their links and names, the questions and the two "Pedir convite".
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
    // U4 (R-01): the place of the form and of the sentence without JavaScript, which is the one a browser can reach.
    const place = page.getElementById('convite');
    expect(place?.querySelector('form')).not.toBeNull();
    expect(place?.querySelector('noscript')).not.toBeNull();
    expect(place?.closest('[data-island]')).toBeNull();
  });

  it('says what to do without JavaScript and hides what needs it (BR4.9)', () => {
    const page = parsed();
    expect(page.querySelector('noscript')?.textContent).toContain(messages.invite.noScript);
    const hidden = [...page.querySelectorAll<HTMLElement>('[data-island]')].map((island) => [
      island.dataset['island'],
      island.classList.contains('noscript:hidden'),
    ]);
    // U4 (T9): the questions stay, with every answer open.
    expect(hidden).toEqual([
      ['theme-toggle', true],
      ['invite-form', true],
      ['faq', false],
    ]);
    const answers = page.querySelectorAll('[data-island="faq"] p');
    expect([...answers].map((answer) => answer.textContent)).toEqual(
      messages.faq.items.map((item) => item.answer),
    );
    expect(page.querySelectorAll('[data-island="faq"] :is(button, [hidden])')).toHaveLength(0);
  });

  it('keeps the sentences of the policy and of the risk beside the form', () => {
    const body = parsed().body.textContent;
    expect(body).toContain(
      'Usamos o seu e-mail só para mandar o convite. Veja a Política de privacidade.',
    );
    expect(body).toContain(messages.hero.risk);
  });

  it('has the sections in the order of the canvas, then the footer (T1)', () => {
    const page = parsed();
    const names = [...page.querySelectorAll('main > section')].map((section) => {
      const title = page.getElementById(section.getAttribute('aria-labelledby') ?? '');
      return section.getAttribute('aria-label') ?? title?.textContent;
    });
    expect(names).toEqual([
      messages.hero.title,
      messages.summary.name,
      messages.features.title,
      messages.how.title,
      messages.modes.title,
      messages.security.title,
      messages.ease.title,
      messages.faq.title,
      messages.finalCall.title,
    ]);
    expect(page.querySelector('main')?.nextElementSibling?.tagName).toBe('FOOTER');
  });

  it('has an h2 per section and an h3 per card, step and question, without a jump (T2)', () => {
    const levels = [...parsed().querySelectorAll('h1, h2, h3, h4, h5, h6')];
    expect(levels.map((heading) => heading.tagName).join(' ')).toBe(
      [
        'H1',
        ...['H2', ...Array<string>(6).fill('H3')], // Funcionalidades
        ...['H2', ...Array<string>(4).fill('H3')], // Como funciona
        'H2', // Simulado e real
        ...['H2', ...Array<string>(4).fill('H3')], // Segurança
        ...['H2', ...Array<string>(4).fill('H3')], // Facilidades
        ...['H2', ...Array<string>(6).fill('H3')], // Perguntas frequentes
        'H2', // the final call
      ].join(' '),
    );
  });

  it('leads each link of the header and of the footer to its section or to its page (F2, F5)', () => {
    const page = parsed();
    const links = (selector: string) =>
      [...page.querySelectorAll(selector)].map((link) => [
        link.textContent,
        link.getAttribute('href'),
      ]);
    const sections = [
      ['Funcionalidades', '#funcionalidades'],
      ['Como funciona', '#como-funciona'],
      ['Segurança', '#seguranca'],
      ['Perguntas', '#perguntas'],
    ];
    expect(links('header nav a')).toEqual(sections);
    expect(links('footer a')).toEqual([
      ...sections,
      ['Termos de uso', `${APP}/termos`],
      ['Política de privacidade', `${APP}/privacidade`],
      ['Aviso de risco', `${APP}/termos#legal-risk-heading`],
      ['administrativo@cubotecnologia.com.br', 'mailto:administrativo@cubotecnologia.com.br'],
    ]);
    for (const [, href] of [...sections, ...links('[data-ask-invite]')]) {
      expect(page.querySelectorAll(href ?? 'none')).toHaveLength(1);
    }
    expect(links('[data-ask-invite]')).toEqual([
      ['Pedir convite', '#convite'],
      ['Pedir convite', '#convite'],
    ]);
  });

  it('names the menus, the region and the images for the screen reader (US1.4)', () => {
    const page = parsed();
    const names = (selector: string) =>
      [...page.querySelectorAll(selector)].map((element) => element.getAttribute('aria-label'));
    expect(names('nav')).toEqual(['Seções do site', 'Produto', 'Legal']);
    expect(names('[role="region"]')).toEqual([messages.preview.region]);
    expect(names('[role="img"]')).toEqual([
      messages.preview.image,
      messages.preview.balances,
      messages.modes.results.image,
    ]);
    const icons = [...page.querySelectorAll('svg')];
    expect(icons.filter((icon) => icon.closest('[aria-hidden="true"]') === null)).toEqual([]);
  });

  it('hides the example numbers from the screen reader and says they are an example (T7, T8)', () => {
    const page = parsed();
    const region = page.querySelector('[data-testid="preview-region"]');
    expect(region?.getAttribute('tabindex')).toBe('0');
    expect(region?.textContent).toContain('WIFUS$ 0,110107▲ +2,1%Completa');
    // The prices are frozen in the page, so the source line carries their date, never "há 2 min".
    expect(region?.textContent).toMatch(
      /Fonte: CoinGecko · \d{2}\/\d{2}\/\d{4} às \d{2}:\d{2} \(Brasília\)/,
    );
    // The visible tag left by founder decision (2026-12-29); the name for the screen reader still says it.
    expect(page.body.textContent).not.toContain('Exemplo ilustrativo');
    expect(region?.querySelector('[role="img"]')?.getAttribute('aria-label')).toContain(
      'exemplo ilustrativo',
    );
    page.querySelectorAll('[aria-hidden="true"]').forEach((element) => element.remove());
    expect(page.body.textContent).not.toMatch(/10\.482,16|2,450000|0,110107|2,1%/);
  });

  it('shows PAPER in US$ and REAL in SOL, each in its block, without a total', () => {
    const page = parsed();
    for (const name of [messages.preview.balances, messages.modes.results.image]) {
      const blocks = page.querySelector(`[role="img"][aria-label="${name}"] > div`)?.children ?? [];
      expect(blocks).toHaveLength(2);
      expect(blocks[0]?.textContent).toMatch(/PAPER.*US\$ 10\.482,16/);
      expect(blocks[0]?.textContent).not.toMatch(/\d SOL/);
      expect(blocks[1]?.textContent).toContain('2,450000 SOL');
      expect(blocks[1]?.textContent).not.toContain('US$');
    }
  });

  it('repeats no id, and every name by id has its target', () => {
    const page = parsed();
    const ids = [...page.querySelectorAll('[id]')].map((element) => element.id);
    expect(new Set(ids).size).toBe(ids.length);
    for (const element of page.querySelectorAll('[aria-labelledby]')) {
      expect(ids).toContain(element.getAttribute('aria-labelledby'));
    }
  });

  it('ends with the risk notice and the name of the company', () => {
    const footer = parsed().querySelector('footer')?.textContent ?? '';
    expect(footer.endsWith(`${messages.footer.risk}Cubo Tecnologia`)).toBe(true);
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

  it('turns on the form, the theme button and the questions without a mismatch', () => {
    expect(error).not.toHaveBeenCalled();
    expect(screen.getByTestId('invite-email')).toBeEnabled();
    expect(screen.getByTestId('invite-submit')).toBeEnabled();
    expect(screen.getByTestId('theme-toggle')).toBeEnabled();
    const questions = messages.faq.items.map((item) =>
      screen.getByRole('button', { name: item.question }).getAttribute('aria-expanded'),
    );
    expect(questions).toEqual(['true', 'false', 'false', 'false', 'false', 'false']);
  });

  it.each(['site-ask-invite', 'site-ask-invite-final'])(
    '"Pedir convite" moves the focus to the field, without the jump of the browser: %s',
    (id) => {
      expect(fireEvent.click(screen.getByTestId(id))).toBe(false);
      expect(screen.getByTestId('invite-email')).toHaveFocus();
    },
  );

  it('and to the received message after the request (BR4.8)', async () => {
    Object.defineProperty(globalThis, 'fetch', {
      value: jest.fn().mockResolvedValue({ status: 202 }),
      configurable: true,
    });
    fireEvent.change(screen.getByTestId('invite-email'), { target: { value: 'a@example.com' } });
    await act(async () => {
      fireEvent.submit(screen.getByTestId('invite-form'));
    });
    for (const id of ['site-ask-invite', 'site-ask-invite-final']) {
      screen.getByTestId('theme-toggle').focus();
      fireEvent.click(screen.getByTestId(id));
      expect(screen.getByRole('status')).toHaveFocus();
    }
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
