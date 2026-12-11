import {
  DARK_CLASS,
  THEME_STORAGE_KEY,
  applyTheme,
  currentTheme,
  readTheme,
  saveTheme,
} from '@/lib/theme/theme';

/**
 * 261210-restyle-v2 U4 (contract C2; BR1.3, BR1.5; US4.1, AC4.1.1): the theme runtime of the admin, a copy of the one of
 * apps/web, with the cases of apps/web. The light theme holds on the first visit and with a missing, invalid or
 * unreadable stored value; `applyTheme` switches the class of <html>; `saveTheme` keeps the choice and swallows a
 * failure to write without an error on the screen. The key memetrade.theme lives in the origin of the admin, apart from
 * the one of apps/web.
 */
describe('the theme runtime of the admin', () => {
  afterEach(() => {
    jest.restoreAllMocks();
    window.localStorage.clear();
    document.documentElement.classList.remove(DARK_CLASS);
  });

  it('uses the key memetrade.theme', () => {
    expect(THEME_STORAGE_KEY).toBe('memetrade.theme');
  });

  it('is light on the first visit, with nothing stored', () => {
    expect(readTheme()).toBe('light');
  });

  it('is dark only when the stored value is exactly dark', () => {
    window.localStorage.setItem(THEME_STORAGE_KEY, 'dark');
    expect(readTheme()).toBe('dark');
    window.localStorage.setItem(THEME_STORAGE_KEY, 'light');
    expect(readTheme()).toBe('light');
  });

  it.each(['DARK', 'dark ', 'true', '{"theme":"dark"}', ''])(
    'is light with the invalid stored value %p',
    (value) => {
      window.localStorage.setItem(THEME_STORAGE_KEY, value);
      expect(readTheme()).toBe('light');
    },
  );

  it('is light, without throwing, when the storage is blocked', () => {
    jest.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new DOMException('blocked', 'SecurityError');
    });
    expect(() => readTheme()).not.toThrow();
    expect(readTheme()).toBe('light');
  });

  it('applyTheme puts and takes the class dark on <html>, and currentTheme reads it', () => {
    applyTheme('dark');
    expect(document.documentElement).toHaveClass('dark');
    expect(currentTheme()).toBe('dark');

    applyTheme('light');
    expect(document.documentElement).not.toHaveClass('dark');
    expect(currentTheme()).toBe('light');
  });

  it('saveTheme keeps the choice under the key, with the values light or dark', () => {
    saveTheme('dark');
    expect(window.localStorage.getItem(THEME_STORAGE_KEY)).toBe('dark');
    saveTheme('light');
    expect(window.localStorage.getItem(THEME_STORAGE_KEY)).toBe('light');
    expect(window.localStorage.length).toBe(1);
  });

  it('a failure to write is swallowed with a warning outside production, never an error', () => {
    jest.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('full', 'QuotaExceededError');
    });
    const warn = jest.spyOn(console, 'warn').mockImplementation(() => undefined);

    expect(() => saveTheme('dark')).not.toThrow();
    expect(warn).toHaveBeenCalledTimes(1);
    expect(warn.mock.calls[0]?.[0]).toMatch(/could not be stored/);
  });

  it('never listens to the storage event: another tab follows on its next load', () => {
    const add = jest.spyOn(window, 'addEventListener');
    readTheme();
    applyTheme('dark');
    saveTheme('dark');
    expect(add.mock.calls.map(([type]) => type)).not.toContain('storage');
  });
});
