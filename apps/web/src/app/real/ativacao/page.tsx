import { ActivationScreen } from '@/features/real/screens/ActivationScreen';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/** 261113-trading-real-bot U6, R1 `/real/ativacao`: terms, consent and the address of the new bot wallet. */
export default function RealActivationPage() {
  return <StandingSwitch full={<ActivationScreen />} />;
}
