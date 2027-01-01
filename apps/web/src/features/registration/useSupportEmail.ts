'use client';

import { useEffect, useState } from 'react';
import { useApi } from '@/lib/api/ApiProvider';

/**
 * 261229-cadastro-usuario U5 and U7: the e-mail of the support, which is the one of the privacy policy. `null` while it
 * is read, without one and after a failure: SupportContact then shows the link to the policy.
 */
export function useSupportEmail(): string | null {
  const api = useApi();
  const [email, setEmail] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    api.getCurrentLegalDocuments().then(
      (documents) => {
        if (active) {
          setEmail(documents.deployment.dpoEmail ?? null);
        }
      },
      () => {
        // The contact stays reachable by the link to the policy, which SupportContact shows without an e-mail.
        if (active) {
          setEmail(null);
        }
      },
    );
    return () => {
      active = false;
    };
  }, [api]);

  return email;
}
