import { GoToDashboard } from '@/features/registration/GoToDashboard';
import { RegistrationPage } from '@/features/registration/RegistrationPage';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/**
 * /cadastro (261229-cadastro-usuario U5; US3.1, US3.3): the registration of who already has an account, or why it was
 * refused, with everything the person can still do. With the app complete it goes to the dashboard. The middleware
 * answers it with Cache-Control no-store (NFR3.3); the address never carries a value.
 */
export default function RegistrationRoute() {
  return <StandingSwitch full={<GoToDashboard />} exits={<RegistrationPage />} />;
}
