import { ScannerScreen } from '@/features/scanner/ScannerScreen';

/** The filters of S3 live in the address, read with useSearchParams (every route is dynamic, see streaming-guard). */
export default function ScannerPage() {
  return <ScannerScreen />;
}
