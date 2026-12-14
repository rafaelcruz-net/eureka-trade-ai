import { AdminShell } from '@/features/layout/AdminShell';
import { RegisterEmailRequestForm } from '@/features/data-requests/RegisterEmailRequestForm';
import { messages } from '@/lib/i18n/messages';

/**
 * u4-data-requests (T6b): a request received by the e-mail of the DPO (US5.6). 261213-canvas-fidelity U1 (BR2.3,
 * BR2.10): the frame draws the h1 of today, which gains the id data-request-new-title (the text does not change).
 */
export default function RegisterDataRequestRoute() {
  return (
    <AdminShell title={messages.dataRequests.form.title} titleId="data-request-new-title">
      <RegisterEmailRequestForm />
    </AdminShell>
  );
}
