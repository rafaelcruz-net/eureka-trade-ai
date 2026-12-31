import { BotDetail } from '@/features/bots/BotDetail';
import { ExitBotDetail } from '@/features/bots/ExitBotDetail';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/** S5, the screen of one PAPER bot (U5). */
export default function BotPage() {
  return <StandingSwitch full={<BotDetail />} exits={<ExitBotDetail />} />;
}
