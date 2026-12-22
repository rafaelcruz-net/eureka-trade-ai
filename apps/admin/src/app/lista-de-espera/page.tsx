import { AdminShell } from '@/features/layout/AdminShell';
import { WaitlistPage } from '@/features/waitlist/WaitlistPage';
import { messages } from '@/lib/i18n/messages';

/**
 * 261221-site-comercial U3 (US4.1; BR4.8): the requests for an invite of the site. The guest app origin builds the link
 * of a new invitation, as in "Convites" (read on the server).
 */
export default function WaitlistRoute() {
  const guestAppOrigin = process.env.GUEST_APP_ORIGIN ?? 'http://localhost:3000';
  return (
    <AdminShell title={messages.waitlist.title} titleId="waitlist-title">
      <WaitlistPage guestAppOrigin={guestAppOrigin} />
    </AdminShell>
  );
}
