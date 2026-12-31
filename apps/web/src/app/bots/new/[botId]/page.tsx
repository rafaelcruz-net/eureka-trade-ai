import { BotWizard } from '@/features/bots/BotWizard';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/** S4, the wizard of a PAPER bot draft (U5). */
export default function BotWizardPage() {
  return <StandingSwitch full={<BotWizard />} />;
}
