import { AdminSessionGate } from '@/features/layout/AdminShell';
import { RealDivergencesScreen } from '@/features/real/screens/RealDivergencesScreen';

/**
 * 261113-trading-real-bot U6, A1 `/real/divergencias`: the divergences and their compensation. 261213-canvas-fidelity
 * U1 (BR2.10): the RealSection of the screen mounts its own AdminShell; the route delivers it inside the session gate.
 */
export default function RealDivergencesRoute() {
  return (
    <AdminSessionGate>
      <RealDivergencesScreen />
    </AdminSessionGate>
  );
}
