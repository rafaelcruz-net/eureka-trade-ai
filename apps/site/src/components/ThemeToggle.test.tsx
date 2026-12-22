import { fireEvent, render, screen } from '@testing-library/react';
import { renderToString } from 'react-dom/server';
import { ThemeToggle } from '@/components/ThemeToggle';
import { messages } from '@/lib/i18n/messages';
import { THEME_STORAGE_KEY } from '@/lib/theme/theme';

/** 261221-site-comercial U1 (BR4.1, BR4.2, SD-10): the theme button, also with the storage blocked. */
describe('the theme button', () => {
  afterEach(() => {
    jest.restoreAllMocks();
    window.localStorage.clear();
    document.documentElement.classList.remove('dark');
  });

  const toggle = () => screen.getByRole('button', { name: messages.header.darkTheme });

  it('is disabled in the generated HTML and on after the script', () => {
    expect(renderToString(<ThemeToggle />)).toMatch(/<button[^>]*\sdisabled=""/);
    render(<ThemeToggle />);
    expect(toggle()).toBeEnabled();
    expect(toggle()).toHaveAttribute('aria-pressed', 'false');
  });

  it('switches the theme, keeps the choice and says whether it is pressed', () => {
    render(<ThemeToggle />);
    fireEvent.click(toggle());
    expect(document.documentElement).toHaveClass('dark');
    expect(toggle()).toHaveAttribute('aria-pressed', 'true');
    expect(window.localStorage.getItem(THEME_STORAGE_KEY)).toBe('dark');
    fireEvent.click(toggle());
    expect(document.documentElement).not.toHaveClass('dark');
    expect(window.localStorage.getItem(THEME_STORAGE_KEY)).toBe('light');
  });

  it('starts pressed when the script of the <head> already applied the dark theme', () => {
    document.documentElement.classList.add('dark');
    render(<ThemeToggle />);
    expect(toggle()).toHaveAttribute('aria-pressed', 'true');
  });

  it('still switches with the storage blocked, only for this opening', () => {
    jest.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('blocked', 'SecurityError');
    });
    jest.spyOn(console, 'warn').mockImplementation(() => undefined);
    render(<ThemeToggle />);
    fireEvent.click(toggle());
    expect(document.documentElement).toHaveClass('dark');
    expect(toggle()).toHaveAttribute('aria-pressed', 'true');
  });
});
