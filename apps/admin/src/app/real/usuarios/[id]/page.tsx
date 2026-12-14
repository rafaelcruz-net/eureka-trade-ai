'use client';

import { useParams } from 'next/navigation';
import { AdminSessionGate } from '@/features/layout/AdminShell';
import { RealUserDetailScreen } from '@/features/real/screens/RealUserDetailScreen';

/**
 * 261113-trading-real-bot U6, A1 `/real/usuarios/[id]`: one person of the REAL and its actions. 261213-canvas-fidelity
 * U1 (BR2.10): the RealSection of the screen mounts its own AdminShell; the route only delivers the screen, inside the
 * session gate.
 */
export default function RealUserRoute() {
  const params = useParams<{ id: string }>();
  return (
    <AdminSessionGate>
      <RealUserDetailScreen userId={params.id} />
    </AdminSessionGate>
  );
}
