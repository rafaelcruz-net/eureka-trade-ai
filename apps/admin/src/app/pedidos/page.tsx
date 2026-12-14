import { AdminShell } from '@/features/layout/AdminShell';
import { AdminDataRequestList } from '@/features/data-requests/AdminDataRequestList';
import { messages } from '@/lib/i18n/messages';

/**
 * u4-data-requests (T6): the data subject requests (US5.3, US5.9). 261213-canvas-fidelity U1 (BR2.10): the frame
 * draws the h1 (data-requests-title).
 */
export default function DataRequestsRoute() {
  return (
    <AdminShell title={messages.dataRequests.title} titleId="data-requests-title">
      <AdminDataRequestList />
    </AdminShell>
  );
}
