import { AdminSessionGate } from '@/features/layout/AdminShell';
import { RealUsersScreen } from '@/features/real/screens/RealUsersScreen';

/**
 * 261113-trading-real-bot U6, A1 `/real`: the people with a bot wallet. 261213-canvas-fidelity U1 (BR2.10): the
 * RealSection of the screen mounts its own AdminShell; the route only delivers the screen, inside the session gate.
 */
export default function RealUsersRoute() {
  return (
    <AdminSessionGate>
      <RealUsersScreen />
    </AdminSessionGate>
  );
}
