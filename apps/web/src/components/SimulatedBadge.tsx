import { Badge } from '@/components/ui/badge';

/**
 * 261121-paper-real-unico U1 (C17; interaction-spec "SimulatedBadge", BR9.1): the label of the simulated mode: an icon
 * hidden from the screen reader, an outline without fill and the text SIMULADO, so color is never the only signal.
 * Display only: it takes no focus and carries no monetary value. The pair of the RealBadge.
 *
 * 261206-frontend-redesign U2 (BR2.12; C2): the same label as the `simulated` Badge of the UI kit, with the same text.
 *
 * 261210-restyle-v2 U1 (C3; BR4.3, BR4.4): the `paper` Badge, the color of the simulated mode only; the same text and
 * test id, the glyph still hidden from the screen reader.
 */
export function SimulatedBadge({ testId = 'simulated-badge' }: { testId?: string }) {
  return (
    <Badge variant="paper" data-testid={testId}>
      <span aria-hidden="true">◇</span> SIMULADO
    </Badge>
  );
}
