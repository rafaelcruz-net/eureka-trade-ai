import { AdminShell } from '@/features/layout/AdminShell';
import { DefaultFilterPage } from '@/features/default-filter/DefaultFilterPage';

/** 261201-bot-delete-discovery U5: the default filter of the automatic discovery and its history (M9, US5.1, US5.2). */
export default function DefaultFilterRoute() {
  return (
    <AdminShell>
      <DefaultFilterPage />
    </AdminShell>
  );
}
