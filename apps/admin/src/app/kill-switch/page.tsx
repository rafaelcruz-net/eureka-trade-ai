import { AdminShell } from '@/features/layout/AdminShell';
import { KillSwitchPage } from '@/features/killswitch/KillSwitchPage';
import { messages } from '@/lib/i18n/messages';

/** The kill switch screen (US7.2). 261213-canvas-fidelity U1 (BR2.10): the frame draws the h1 (kill-switch-title). */
export default function KillSwitchRoute() {
  return (
    <AdminShell title={messages.killSwitch.title} titleId="kill-switch-title">
      <KillSwitchPage />
    </AdminShell>
  );
}
