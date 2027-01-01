import { BlockedPage } from '@/features/account-block/BlockedPage';
import { GoToDashboard } from '@/features/registration/GoToDashboard';
import { BLOCKED_PATH } from '@/features/standing/standing';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/**
 * /conta-bloqueada (261229-cadastro-usuario U7; US6.3; board 10): what the person of a blocked account can still do.
 * Without a block it goes to the dashboard, or to the registration when that is what is missing. The middleware answers
 * it with Cache-Control no-store.
 */
export default function BlockedRoute() {
  return (
    <StandingSwitch
      ownPath={BLOCKED_PATH}
      full={<GoToDashboard from={BLOCKED_PATH} />}
      exits={<BlockedPage />}
    />
  );
}
