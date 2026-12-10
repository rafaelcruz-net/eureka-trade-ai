'use client';

import { Moon } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { messages } from '@/lib/i18n/messages';
import { useTheme } from '@/lib/theme/useTheme';
import { cn } from '@/lib/utils';

/**
 * 261210-restyle-v2 U1 (contract C2; BR2.1, BR2.2, BR2.4; US1.2): the "Tema escuro" button of the top bar and of the
 * header of the screens without a session. A toggle button: the text stays "Tema escuro" in both themes and
 * `aria-pressed` tells whether the dark theme is on. A click, Enter or Space switches the theme at once (no animation)
 * and keeps the choice in this browser; the focus stays on the button. The moon icon is decorative.
 */
export function ThemeToggle({
  label = messages.theme.darkToggle,
  className,
}: {
  label?: string;
  className?: string;
}) {
  const { theme, toggle } = useTheme();
  return (
    <Button
      type="button"
      variant="outline"
      size="sm"
      aria-pressed={theme === 'dark'}
      className={cn('bg-card', className)}
      data-testid="theme-toggle"
      onClick={toggle}
    >
      <Moon aria-hidden="true" />
      {label}
    </Button>
  );
}
