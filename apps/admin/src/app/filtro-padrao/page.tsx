import { AdminShell } from '@/features/layout/AdminShell';
import { DefaultFilterPage } from '@/features/default-filter/DefaultFilterPage';
import { messages } from '@/lib/i18n/messages';

/**
 * 261201-bot-delete-discovery U5: the default filter of the automatic discovery and its history (M9, US5.1, US5.2).
 * 261213-canvas-fidelity U1 (BR2.10): the frame draws the h1 (default-filter-title).
 */
export default function DefaultFilterRoute() {
  return (
    <AdminShell title={messages.defaultFilter.title} titleId="default-filter-title">
      <DefaultFilterPage />
    </AdminShell>
  );
}
