'use client';

import { useRouter } from 'next/navigation';
import { messages } from '@/lib/i18n/messages';
import { useSession } from '@/features/auth/SessionProvider';
import { CanvasButton } from '@/components/ui/canvas/button';

/**
 * "Sair" (F3): revokes the session on the server, drops the in-memory token and returns to the entry.
 *
 * 261216-web-canvas-fidelity U1 (BR1.7; WebTop): the quiet button of the canvas, 40 px, 0 16 px, the support color.
 */
export function SignOutButton() {
  const session = useSession();
  const router = useRouter();

  async function signOut() {
    await session.signOut();
    router.replace('/entrar');
  }

  return (
    <CanvasButton
      type="button"
      variant="quiet"
      size="sm"
      data-testid="app-sign-out-button"
      onClick={() => void signOut()}
    >
      {messages.app.signOut}
    </CanvasButton>
  );
}
