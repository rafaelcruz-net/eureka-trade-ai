import { AdminSessionGate } from '@/features/layout/AdminShell';
import { RealTokensScreen } from '@/features/real/screens/RealTokensScreen';

/**
 * 261113-trading-real-bot U6, A1 `/real/tokens`: the tokens blocked for every bot wallet. 261213-canvas-fidelity U1
 * (BR2.10): the RealSection of the screen mounts its own AdminShell; the route delivers it inside the session gate.
 */
export default function RealTokensRoute() {
  return (
    <AdminSessionGate>
      <RealTokensScreen />
    </AdminSessionGate>
  );
}
