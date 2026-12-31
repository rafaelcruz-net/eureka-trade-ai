'use client';

import { useSession } from '@/features/auth/SessionProvider';
import { DpoEmail } from '@/features/legal/DeploymentFields';
import { legalMessages } from '@/features/legal/messages';
import { mutedText } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';

/**
 * "Fazer um pedido" (FR2.4, BR1.12): with a session it leads to the Account (where requests are made), without one to
 * the entry; there is no public form. Who cannot sign in (anonymized account, lost wallet) writes to the data
 * protection officer, whose e-mail is shown below (or "a definir").
 */
export function RequestButton({ dpoEmail }: { dpoEmail: string | null }) {
  // 261229-cadastro-usuario U5 (F1 item 6): a public document does not wait for the standing of the account.
  const { signedIn } = useSession();
  return (
    // 261206-frontend-redesign U2 (W14): the link with the look of the primary Button of the theme.
    <div className="grid justify-items-start gap-2" data-testid="legal-request">
      <a
        className={buttonVariants()}
        href={signedIn ? '/conta' : '/entrar'}
        data-testid="legal-request-button"
      >
        {legalMessages.requestButton}
      </a>
      <p className={mutedText}>
        {signedIn ? legalMessages.requestWithSession : legalMessages.requestWithoutSession}
      </p>
      <p data-testid="legal-request-email">
        {legalMessages.requestByEmail} <DpoEmail email={dpoEmail} testId="legal-request-dpo" />
      </p>
    </div>
  );
}
