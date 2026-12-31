import { BotCreate } from '@/features/bots/BotCreate';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/** F1 step 1: template and name of a new PAPER bot (U5). */
export default function NewBotPage() {
  return <StandingSwitch full={<BotCreate />} />;
}
