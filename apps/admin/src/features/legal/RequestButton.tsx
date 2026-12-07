import { mutedText } from '@/components/screen-classes';
import { buttonVariants } from '@/components/ui/button';
import { DpoEmail } from '@/features/legal/DeploymentFields';
import { legalMessages } from '@/features/legal/messages';

/**
 * "Fazer um pedido" in the administrator app (FR2.4, BR1.12): requests of data subjects are made in the Account of the
 * GUEST app, and the administrator app never holds a guest session, so the button always leads to the guest entry
 * (where a signed-in guest reaches the Account). Who cannot sign in writes to the data protection officer.
 */
export function RequestButton({
  dpoEmail,
  guestAppOrigin,
}: {
  dpoEmail: string | null;
  guestAppOrigin: string;
}) {
  return (
    // 261206-frontend-redesign U4 (A17): the link with the look of the primary Button of the theme, as in apps/web.
    <div className="grid justify-items-start gap-2" data-testid="legal-request">
      <a
        className={buttonVariants()}
        href={`${guestAppOrigin.replace(/\/+$/, '')}/entrar`}
        data-testid="legal-request-button"
      >
        {legalMessages.requestButton}
      </a>
      <p className={mutedText}>{legalMessages.requestGuestApp}</p>
      <p data-testid="legal-request-email">
        {legalMessages.requestByEmail} <DpoEmail email={dpoEmail} testId="legal-request-dpo" />
      </p>
    </div>
  );
}
