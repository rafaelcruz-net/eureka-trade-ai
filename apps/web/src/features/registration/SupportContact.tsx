import { textLinkClasses } from '@/components/screen-classes';
import { DpoEmail } from '@/features/legal/DeploymentFields';
import { registrationMessages } from '@/features/registration/messages';

const text = registrationMessages;

/**
 * The contact of the support, which is the one of the privacy policy; when the environment does not set it, the page of
 * the policy has it. 261229-cadastro-usuario U5: taken out of InviteScreen, unchanged, for the refusal of `/cadastro`.
 */
export function SupportContact({
  email,
  label = text.notConcluded.contact,
}: {
  email: string | null | undefined;
  label?: string;
}) {
  if (email) {
    return (
      <p>
        {label}
        {': '}
        <DpoEmail email={email} testId="registration-support" />
      </p>
    );
  }
  return (
    <a
      href="/privacidade"
      target="_blank"
      rel="noopener noreferrer"
      className={textLinkClasses}
      data-testid="registration-support"
    >
      {text.notConcluded.policy} <span className="sr-only">{text.newTab}</span>
    </a>
  );
}
