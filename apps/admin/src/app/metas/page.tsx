import { AdminShell } from '@/features/layout/AdminShell';
import { BetaGoalsPage } from '@/features/beta-goals/BetaGoalsPage';

/** 261201-bot-delete-discovery U5: the goals of the beta (US5.4). */
export default function BetaGoalsRoute() {
  return (
    <AdminShell>
      <BetaGoalsPage />
    </AdminShell>
  );
}
