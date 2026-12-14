import { AdminShell } from '@/features/layout/AdminShell';
import { BetaGoalsPage } from '@/features/beta-goals/BetaGoalsPage';
import { messages } from '@/lib/i18n/messages';

/**
 * 261201-bot-delete-discovery U5: the goals of the beta (US5.4). 261213-canvas-fidelity U1 (BR2.10): the frame draws
 * the h1 (beta-goals-title).
 */
export default function BetaGoalsRoute() {
  return (
    <AdminShell title={messages.betaGoals.title} titleId="beta-goals-title">
      <BetaGoalsPage />
    </AdminShell>
  );
}
