import { ScannerScreen } from '@/features/scanner/ScannerScreen';
import { StandingSwitch } from '@/features/standing/StandingSwitch';

/** The filters of S3 live in the address, read with useSearchParams (every route is dynamic, see streaming-guard). */
export default function ScannerPage() {
  return <StandingSwitch full={<ScannerScreen />} />;
}
