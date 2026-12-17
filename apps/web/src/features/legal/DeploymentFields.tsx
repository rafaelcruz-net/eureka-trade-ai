import { definitionListClasses, textLinkClasses } from '@/components/screen-classes';
import { cn } from '@/lib/utils';
import { legalMessages } from '@/features/legal/messages';

const labels = legalMessages.deployment;

/**
 * The fields of the policy that depend on the environment (BR1.6, FR1.3): an absent field reads "a definir". The
 * e-mail of the data protection officer is text and a `mailto:` link, never a form (NFR1.2).
 */
export function DeploymentFields({
  storageLocation,
  internationalTransfer,
  dpoEmail,
}: {
  storageLocation: string | null;
  internationalTransfer: string | null;
  dpoEmail: string | null;
}) {
  return (
    // 261206-frontend-redesign U2 (W14): the label and value pairs of the theme.
    <dl className={definitionListClasses} data-testid="legal-deployment">
      <dt>{labels.storageLocation}</dt>
      <dd data-testid="legal-deployment-storage">{storageLocation ?? legalMessages.toBeDefined}</dd>
      <dt>{labels.internationalTransfer}</dt>
      <dd data-testid="legal-deployment-transfer">
        {internationalTransfer ?? legalMessages.toBeDefined}
      </dd>
      <dt>{labels.dpoEmail}</dt>
      <dd data-testid="legal-deployment-dpo">
        <DpoEmail email={dpoEmail} />
      </dd>
    </dl>
  );
}

/** The e-mail as a `mailto:` link, or "a definir". */
export function DpoEmail({ email, testId }: { email: string | null; testId?: string }) {
  if (!email) {
    return <span data-testid={testId}>{legalMessages.toBeDefined}</span>;
  }
  return (
    <a href={`mailto:${email}`} className={cn(textLinkClasses, 'break-all')} data-testid={testId}>
      {email}
    </a>
  );
}
