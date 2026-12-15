import { Badge } from '@/components/ui/badge';
import { realMessages as text } from '@/features/real/messages';

/**
 * 261113-trading-real-bot U6 (BR7.1, U6-NFR6.4; design-system-mapping.md `color.real`): the REAL label: text and the
 * color of the design system, never the color alone. The pair of the PAPER tag.
 *
 * 261206-frontend-redesign U3 (BR3.1): the `real` Badge of the UI kit.
 *
 * 261210-restyle-v2 U1 (C3; BR4.3 to BR4.5): the `real` Badge takes the violet pair of the REAL in both themes (the
 * color of the real money only, never mistaken for a warning).
 *
 * 261213-canvas-fidelity U4 (BR6.1; founder Q1): only the text "REAL", as the badge of the artboards; the hidden "◆"
 * leaves. The test id of each place stays.
 */
export function RealBadge({ testId = 'real-badge' }: { testId?: string }) {
  return (
    <Badge variant="real" className="align-middle" data-testid={testId}>
      {text.badge}
    </Badge>
  );
}
