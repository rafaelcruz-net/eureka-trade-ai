/**
 * 261210-restyle-v2 U1 (contract C2; BR1.1, BR2.2, BR2.3, BR3.2): the theme runtime. The choice of the person is kept
 * ONLY in the browser storage of this device, under one key, with the values `light` or `dark`; nothing goes to the API,
 * the server or the database. Any other value, a missing value or a storage that throws (blocked, private mode) is the
 * light theme. The module never listens to the `storage` event: another tab follows the choice on its next load.
 *
 * ThemeScript.tsx applies the same rule before the first paint; this module serves the "Tema escuro" button after it.
 */
export const THEME_STORAGE_KEY = 'memetrade.theme';

export type Theme = 'light' | 'dark';

/** The class on <html> that switches the palette of theme.css. */
export const DARK_CLASS = 'dark';

/** The stored choice: `dark` only when the stored value is exactly `dark`; anything else, or any failure, is light. */
export function readTheme(): Theme {
  try {
    return window.localStorage.getItem(THEME_STORAGE_KEY) === 'dark' ? 'dark' : 'light';
  } catch {
    // A blocked storage is not an error for the person: the page stays light (BR3.2).
    return 'light';
  }
}

/** Puts or takes the class `dark` on <html>, at once and without animation (BR2.1). */
export function applyTheme(theme: Theme): void {
  document.documentElement.classList.toggle(DARK_CLASS, theme === 'dark');
}

/** The theme the page shows now, read from <html> (the script of the <head> may have set it before React). */
export function currentTheme(): Theme {
  return document.documentElement.classList.contains(DARK_CLASS) ? 'dark' : 'light';
}

/**
 * Keeps the choice for the next loads. A failure to write (blocked or full storage) leaves the switch valid on the
 * current page, with no error on the screen; outside production it is logged as a warning, never silently (BR2.2).
 */
export function saveTheme(theme: Theme): void {
  try {
    window.localStorage.setItem(THEME_STORAGE_KEY, theme);
  } catch (failure) {
    if (process.env.NODE_ENV !== 'production') {
      console.warn('The theme choice could not be stored; it holds on this page only.', failure);
    }
  }
}
