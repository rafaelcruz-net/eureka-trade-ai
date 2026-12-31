import { DepositWithdrawScreen } from '@/features/real/screens/DepositWithdrawScreen';
import { ExitWithdraw } from '@/features/real/exits/ExitWithdraw';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/** 261113-trading-real-bot U6, R6 `/real/deposito-saque`: the deposit address and the withdrawal, always available. */
export default function RealDepositWithdrawPage() {
  return <StandingSwitch full={<DepositWithdrawScreen />} exits={<ExitWithdraw />} />;
}
