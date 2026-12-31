import { ModeScreen } from '@/features/real/screens/ModeScreen';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/** 261113-trading-real-bot U6, R3 `/real/modo`: how the bot operates with real money. */
export default function RealModePage() {
  return <StandingSwitch full={<ModeScreen />} />;
}
