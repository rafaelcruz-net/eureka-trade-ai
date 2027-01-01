import { GoToDashboard } from '@/features/registration/GoToDashboard';
import { RegistrationPage } from '@/features/registration/RegistrationPage';
import { REGISTRATION_PATH } from '@/features/standing/standing';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/**
 * /cadastro (261229-cadastro-usuario U5; US3.1, US3.3): the registration of who already has an account, or why it was
 * refused, with everything the person can still do. With the app complete it goes to the dashboard, and with the
 * account blocked (U7) to the page of the block. The middleware
 * answers it with Cache-Control no-store (NFR3.3); the address never carries a value.
 */
export default function RegistrationRoute() {
  return (
    <StandingSwitch
      ownPath={REGISTRATION_PATH}
      full={<GoToDashboard />}
      exits={<RegistrationPage />}
    />
  );
}
