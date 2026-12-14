import { AdminSessionGate } from '@/features/layout/AdminShell';
import { RealRestoreScreen } from '@/features/real/screens/RealRestoreScreen';

/**
 * 261113-trading-real-bot U6, A1 `/real/restauracao`: the confirmation of the restore. 261213-canvas-fidelity U1
 * (BR2.10): the RealSection of the screen mounts its own AdminShell; the route delivers it inside the session gate.
 */
export default function RealRestoreRoute() {
  return (
    <AdminSessionGate>
      <RealRestoreScreen />
    </AdminSessionGate>
  );
}
