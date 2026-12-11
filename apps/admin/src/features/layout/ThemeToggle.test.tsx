import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ThemeToggle } from '@/features/layout/ThemeToggle';
import { messages } from '@/lib/i18n/messages';
import { THEME_STORAGE_KEY } from '@/lib/theme/theme';

/**
 * 261210-restyle-v2 U4 (contract C2; BR1.3; US4.1, AC4.1.1): the "Tema escuro" button of the admin, a copy of the one of
 * apps/web. Its name comes from the catalog of the admin, with the text of apps/web; aria-pressed follows the theme of
 * <html>, a click, Enter or Space switches the theme at once and keeps the choice, and the focus stays on the button.
 */
describe('ThemeToggle of the admin', () => {
  afterEach(() => {
    jest.restoreAllMocks();
    window.localStorage.clear();
    document.documentElement.classList.remove('dark');
  });

  function button() {
    return screen.getByRole('button', { name: messages.theme.darkToggle });
  }

  it('is a toggle button with the fixed text of the catalog and a decorative icon', () => {
    render(<ThemeToggle />);

    expect(messages.theme.darkToggle).toBe('Tema escuro');
    expect(button()).toHaveTextContent('Tema escuro');
    expect(button()).toHaveAttribute('aria-pressed', 'false');
    expect(button()).toHaveAttribute('data-testid', 'theme-toggle');
    expect(button().querySelector('svg')).toHaveAttribute('aria-hidden', 'true');
  });

  it('starts pressed when the script of the <head> already applied the dark theme', () => {
    document.documentElement.classList.add('dark');
    render(<ThemeToggle />);

    expect(button()).toHaveAttribute('aria-pressed', 'true');
  });

  it('a click switches to dark and back to light, keeping the text and the choice', async () => {
    render(<ThemeToggle />);

    await userEvent.click(button());
    expect(document.documentElement).toHaveClass('dark');
    expect(button()).toHaveAttribute('aria-pressed', 'true');
    expect(window.localStorage.getItem(THEME_STORAGE_KEY)).toBe('dark');

    await userEvent.click(button());
    expect(document.documentElement).not.toHaveClass('dark');
    expect(button()).toHaveAttribute('aria-pressed', 'false');
    expect(window.localStorage.getItem(THEME_STORAGE_KEY)).toBe('light');
  });

  it('works with Enter and Space and keeps the focus on the button', async () => {
    render(<ThemeToggle />);
    button().focus();

    await userEvent.keyboard('{Enter}');
    expect(document.documentElement).toHaveClass('dark');
    expect(button()).toHaveFocus();

    await userEvent.keyboard(' ');
    expect(document.documentElement).not.toHaveClass('dark');
    expect(button()).toHaveFocus();
  });

  it('still switches the page when the choice cannot be stored, without an error on the screen', async () => {
    jest.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('blocked', 'SecurityError');
    });
    jest.spyOn(console, 'warn').mockImplementation(() => undefined);
    render(<ThemeToggle />);

    await userEvent.click(button());
    expect(document.documentElement).toHaveClass('dark');
    expect(button()).toHaveAttribute('aria-pressed', 'true');
    expect(screen.queryByRole('alert')).toBeNull();
  });

  it('draws the focus ring of the theme and takes the text a screen gives', () => {
    render(<ThemeToggle label="Outro rótulo" className="ml-auto" />);

    const toggle = screen.getByRole('button', { name: 'Outro rótulo' });
    expect(toggle).toHaveClass('focus-visible:ring-2', 'focus-visible:ring-ring', 'ml-auto');
  });
});
