'use client';

import { useParams } from 'next/navigation';
import { AdminSessionGate } from '@/features/layout/AdminShell';
import { AdminDataRequestDetail } from '@/features/data-requests/AdminDataRequestDetail';

/**
 * u4-data-requests (T6a, T6c): one data subject request (US5.3 to US5.6). 261213-canvas-fidelity U1 (BR2.10): the
 * detail mounts its own AdminShell, with the title of the request once it loads; the route only delivers the screen,
 * inside the session gate, so the read of the request never starts without a session.
 */
export default function DataRequestRoute() {
  const params = useParams<{ id: string }>();
  return (
    <AdminSessionGate>
      <AdminDataRequestDetail requestId={params.id} />
    </AdminSessionGate>
  );
}
