'use client';

import { Monitor } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Alert, AlertDescription } from '@/components/ui/alert';
import { messages } from '@/lib/i18n/messages';

export const DESKTOP_MIN_WIDTH = 1280;

/** u1-legal-documents (BR1.13): the public legal pages adapt from 320 px on and never show the desktop-only notice. */
export const LEGAL_PATHS = ['/termos', '/privacidade'];

export function isLegalPath(pathname: string): boolean {
  return LEGAL_PATHS.some((path) => pathname === path || pathname.startsWith(`${path}/`));
}

/** Shows the desktop-only notice below 1280 px (NFR14.1); the rest of the app stays usable. */
export function DesktopOnlyNotice() {
  const [narrow, setNarrow] = useState(false);

  useEffect(() => {
    if (isLegalPath(window.location.pathname)) {
      return undefined;
    }
    const query = window.matchMedia(`(max-width: ${DESKTOP_MIN_WIDTH - 1}px)`);
    const update = () => setNarrow(query.matches);
    update();
    query.addEventListener('change', update);
    return () => query.removeEventListener('change', update);
  }, []);

  if (!narrow) {
    return null;
  }
  // 261206-frontend-redesign U1 (BR1.14): the same notice, role and test id, in an Alert of the theme.
  // 261210-restyle-v2 U1 (BR5.2): the warning Alert now takes the warning background and border of the theme.
  return (
    <Alert
      role="status"
      variant="warning"
      className="rounded-none border-x-0 border-t-0"
      data-testid="desktop-only-notice"
    >
      <Monitor aria-hidden="true" />
      <AlertDescription className="text-foreground">{messages.app.desktopOnly}</AlertDescription>
    </Alert>
  );
}
