import { buttonVariants } from '@/components/ui/button';
import { canvasNoticeVariants } from '@/components/ui/canvas/notice';
import { registrationMessages } from '@/features/registration/messages';
import { cn } from '@/lib/utils';

const text = registrationMessages;

const ALERT_NOTICE = cn(canvasNoticeVariants({ variant: 'warning' }), 'flex-col items-start');

/** Why the form was not taken: the limit of attempts, or no answer. What was typed stays in both. */
export type FormNotice = { kind: 'limited'; seconds?: number } | { kind: 'failed' };

/**
 * The notice above the button of the registration (board CadastroAvisos). "Tentar de novo" is a submit of the same
 * form: nothing is ever sent again by itself. 261229-cadastro-usuario U5: taken out of InviteScreen, unchanged.
 */
export function RegistrationNotice({ notice }: { notice: FormNotice }) {
  if (notice.kind === 'limited') {
    return (
      <div role="alert" className={ALERT_NOTICE} data-testid="registration-limited">
        <p>{notice.seconds ? text.limited(notice.seconds) : text.limitedNoWait}</p>
        <p>{text.kept}</p>
      </div>
    );
  }
  return (
    <div role="alert" className={ALERT_NOTICE} data-testid="registration-check-failed">
      <p className="font-semibold">{text.checkFailedTitle}</p>
      <p>
        {text.checkFailedBody} {text.kept}
      </p>
      <button
        type="submit"
        className={buttonVariants({ variant: 'outline' })}
        data-testid="registration-check-retry"
      >
        {text.retry}
      </button>
    </div>
  );
}
