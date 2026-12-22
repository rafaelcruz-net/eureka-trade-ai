import { Moon } from 'lucide-react';
import { useEffect, useState } from 'react';
import { outlinePill } from '@/components/pill';
import { messages } from '@/lib/i18n/messages';
import { useTheme } from '@/lib/theme/useTheme';

/**
 * 261221-site-comercial U1 (BR4.1, BR4.10, SD-10): the "Tema escuro" button. The text is the same in both themes and
 * `aria-pressed` tells whether the dark one is on. In the generated HTML it is disabled, and the script of the site
 * turns it on. Below 480 px only the moon shows, with the same accessible name.
 */
export function ThemeToggle() {
  const { theme, toggle } = useTheme();
  const [active, setActive] = useState(false);

  useEffect(() => {
    setActive(true);
  }, []);

  return (
    <button
      type="button"
      aria-pressed={theme === 'dark'}
      disabled={!active}
      className={outlinePill('min-h-11 min-w-11 gap-2 text-sm min-[480px]:px-3.5')}
      data-testid="theme-toggle"
      onClick={toggle}
    >
      <Moon aria-hidden="true" size={18} strokeWidth={1.8} />
      <span className="sr-only min-[480px]:not-sr-only">{messages.header.darkTheme}</span>
    </button>
  );
}
