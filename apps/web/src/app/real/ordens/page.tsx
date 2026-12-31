import { OrdersScreen } from '@/features/real/screens/OrdersScreen';
import { ExitOrders } from '@/features/real/exits/ExitOrders';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/** 261113-trading-real-bot U6, R5 `/real/ordens`: the REAL orders of the person. */
export default function RealOrdersPage() {
  return <StandingSwitch full={<OrdersScreen />} exits={<ExitOrders />} />;
}
