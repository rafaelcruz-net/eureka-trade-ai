import { AdminShell } from '@/features/layout/AdminShell';
import { UsersPage } from '@/features/users/UsersPage';
import { messages } from '@/lib/i18n/messages';

/** 261229-cadastro-usuario U6 (US5.1 to US5.3): the people with an account in use. */
export default function UsersRoute() {
  return (
    <AdminShell title={messages.users.title} titleId="users-title">
      <UsersPage />
    </AdminShell>
  );
}
