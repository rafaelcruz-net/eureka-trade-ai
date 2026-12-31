import { BotList } from '@/features/bots/BotList';
import { ExitBotList } from '@/features/bots/ExitBotList';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/** The bot list (U5); 261121-paper-real-unico U3 reads the filter by mode from `?mode=`. */
export default function BotsPage() {
  return <StandingSwitch full={<BotList />} exits={<ExitBotList />} />;
}
