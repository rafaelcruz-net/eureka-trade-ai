import { Badge } from '@/components/ui/badge';

/**
 * 261121-paper-real-unico U1 (C17; interaction-spec "SimulatedBadge", BR9.1): the label of the simulated mode: an icon
 * hidden from the screen reader, an outline without fill and the text SIMULADO, so color is never the only signal.
 * Display only: it takes no focus and carries no monetary value. The pair of the RealBadge.
 *
 * 261206-frontend-redesign U2 (BR2.12; C2): the same label as the `simulated` Badge of the UI kit, with the same text.
 */
export function SimulatedBadge({ testId = 'simulated-badge' }: { testId?: string }) {
  return (
    <Badge variant="simulated" data-testid={testId}>
      <span aria-hidden="true">◇</span> SIMULADO
    </Badge>
  );
}
