import { AdminShell } from '@/features/layout/AdminShell';
import { SystemStatusPage } from '@/features/status/SystemStatusPage';
import { messages } from '@/lib/i18n/messages';

/**
 * A1: the system status is the home of the administrator app. 261213-canvas-fidelity U1 (BR2.10): the frame draws
 * the h1 "Estado do sistema" (status-title).
 */
export default function StatusRoute() {
  return (
    <AdminShell title={messages.status.title} titleId="status-title">
      <SystemStatusPage />
    </AdminShell>
  );
}
