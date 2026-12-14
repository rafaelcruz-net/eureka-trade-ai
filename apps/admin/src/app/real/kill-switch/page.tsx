import { AdminSessionGate } from '@/features/layout/AdminShell';
import { RealKillSwitchScreen } from '@/features/real/screens/RealKillSwitchScreen';

/**
 * 261113-trading-real-bot U6, A1 `/real/kill-switch`: the kill switch REAL, apart from the one of the PAPER. 261213-
 * canvas-fidelity U1 (BR2.10): the RealSection of the screen mounts its own AdminShell; the route delivers it inside
 * the session gate.
 */
export default function RealKillSwitchRoute() {
  return (
    <AdminSessionGate>
      <RealKillSwitchScreen />
    </AdminSessionGate>
  );
}
