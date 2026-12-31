import { AccountScreen } from '@/features/account/AccountScreen';
import { ExitAccount } from '@/features/account/ExitAccount';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/** /conta (US1.5); the middleware answers it with Cache-Control no-store (NFR6.5). */
export default function AccountPage() {
  return <StandingSwitch full={<AccountScreen />} exits={<ExitAccount />} />;
}
