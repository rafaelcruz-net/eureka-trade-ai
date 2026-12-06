import { Database, TriangleAlert } from 'lucide-react';
import type { ScannerPage } from '@/lib/api/guest-api';
import { messages } from '@/lib/i18n/messages';
import { Alert, AlertDescription } from '@/components/ui/alert';

const text = messages.scanner.dataSource;

type DataSource = ScannerPage['dataSource'];

/** Only an HTTPS link of the attribution becomes a link; anything else stays plain text. */
function safeLink(url: string): string | null {
  try {
    const parsed = new URL(url);
    return parsed.protocol === 'https:' ? parsed.toString() : null;
  } catch {
    return null;
  }
}

/**
 * 261113-trading-real-bot U2 (BR1.8, NFR7.1): where the market data comes from. With the real source, the attribution
 * its provider requires ("Dados: CoinGecko") with its link; with a simulated source, a visible warning in text and icon,
 * never only color. Each state has its own test id.
 *
 * 261206-frontend-redesign U1 (W3; BR1.15, BR1.17): the same states, texts and test ids, in Alerts of the theme (warning
 * for the simulated source, neutral for the attribution).
 */
export function DataSourceNotice({
  dataSource,
  testIdPrefix,
}: {
  dataSource: DataSource | undefined;
  testIdPrefix: string;
}) {
  if (!dataSource) {
    return null;
  }
  if (dataSource.kind === 'SIMULATED') {
    return (
      <Alert variant="warning" data-testid={`${testIdPrefix}-simulated-active`}>
        <TriangleAlert aria-hidden="true" />
        <AlertDescription className="text-foreground">
          <p className="m-0">
            <span aria-hidden="true">⚠ </span>
            {text.simulatedActive}
          </p>
        </AlertDescription>
      </Alert>
    );
  }
  const attribution = dataSource.attribution;
  if (!attribution) {
    return null;
  }
  const href = safeLink(attribution.url);
  return (
    <Alert data-testid={`${testIdPrefix}-attribution`}>
      <Database aria-hidden="true" />
      <AlertDescription>
        <p className="m-0">
          {href ? (
            <a
              href={href}
              target="_blank"
              rel="noopener noreferrer"
              className="text-primary underline-offset-4 hover:underline"
            >
              {attribution.text}
              <span className="sr-only"> {text.opensInNewTab}</span>
            </a>
          ) : (
            attribution.text
          )}
        </p>
      </AlertDescription>
    </Alert>
  );
}
