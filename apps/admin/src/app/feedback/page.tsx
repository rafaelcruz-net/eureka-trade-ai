import { AdminShell } from '@/features/layout/AdminShell';
import { FeedbackListPage } from '@/features/feedback/FeedbackListPage';
import { messages } from '@/lib/i18n/messages';

/** The comments of the guests (US6.1). 261213-canvas-fidelity U1 (BR2.10): the frame draws the h1 (feedback-title). */
export default function FeedbackRoute() {
  return (
    <AdminShell title={messages.feedback.title} titleId="feedback-title">
      <FeedbackListPage />
    </AdminShell>
  );
}
