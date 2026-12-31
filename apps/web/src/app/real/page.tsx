import { OverviewScreen } from '@/features/real/screens/OverviewScreen';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/** 261113-trading-real-bot U6, R2 `/real`: the overview of the bot wallet, with the cap and the P&L REAL. */
export default function RealOverviewPage() {
  return <StandingSwitch full={<OverviewScreen />} />;
}
