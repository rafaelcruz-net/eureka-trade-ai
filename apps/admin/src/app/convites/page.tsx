import { AdminShell } from '@/features/layout/AdminShell';
import { InvitesPage } from '@/features/invites/InvitesPage';
import { messages } from '@/lib/i18n/messages';

/**
 * A2: the invitations. The guest app origin builds the link of a new invitation (read on the server). 261213-canvas-
 * fidelity U1 (BR2.10): the frame draws the h1 "Convites" (invites-title).
 */
export default function InvitesRoute() {
  const guestAppOrigin = process.env.GUEST_APP_ORIGIN ?? 'http://localhost:3000';
  return (
    <AdminShell title={messages.invites.title} titleId="invites-title">
      <InvitesPage guestAppOrigin={guestAppOrigin} />
    </AdminShell>
  );
}
