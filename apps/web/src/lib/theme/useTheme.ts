'use client';

import { useCallback, useEffect, useState } from 'react';
import { applyTheme, currentTheme, saveTheme, type Theme } from '@/lib/theme/theme';

/**
 * 261210-restyle-v2 U1 (contract C2; BR2.1, BR2.2): the state of the "Tema escuro" button. The theme is read from <html>
 * on mount (the script of the <head> already applied the stored choice before the first paint, so the server render,
 * which knows nothing of the browser storage, starts light and is corrected here without a flash of the page).
 * `toggle` applies the other theme at once and keeps it.
 */
export function useTheme(): { theme: Theme; toggle: () => void } {
  const [theme, setTheme] = useState<Theme>('light');

  useEffect(() => {
    setTheme(currentTheme());
  }, []);

  const toggle = useCallback(() => {
    const next: Theme = currentTheme() === 'dark' ? 'light' : 'dark';
    applyTheme(next);
    setTheme(next);
    saveTheme(next);
  }, []);

  return { theme, toggle };
}
