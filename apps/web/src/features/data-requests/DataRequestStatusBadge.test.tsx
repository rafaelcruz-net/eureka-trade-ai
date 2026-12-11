import { render, screen } from '@testing-library/react';
import type { DataRequestStatus } from '@/lib/api/guest-api';
import {
  DATA_REQUEST_STATUS_VARIANTS,
  DataRequestStatusBadge,
  dataRequestStatusVariant,
} from '@/features/data-requests/DataRequestStatusBadge';

/** 261210-restyle-v2 U2 (BR1.4; AC2.2.1): the situation of a data request in a badge of a fixed variant. */
describe('DataRequestStatusBadge', () => {
  it.each([
    ['RECEIVED', 'neutral', 'Recebido'],
    ['AWAITING_VERIFICATION', 'neutral', 'Aguardando verificação'],
    ['IN_PROGRESS', 'warning', 'Em andamento'],
    ['DONE', 'success', 'Concluído'],
    ['REFUSED', 'error', 'Recusado'],
  ] as const)('%s is the %s badge with the text "%s" only', (status, variant, label) => {
    render(<DataRequestStatusBadge status={status} testId="data-requests-row-status" />);

    const badge = screen.getByTestId('data-requests-row-status');
    expect(badge).toHaveAttribute('data-slot', 'badge');
    expect(badge).toHaveClass(`bg-badge-${variant}-bg`, `text-badge-${variant}-fg`);
    expect(badge.textContent).toBe(label);
  });

  it('maps every status of the contract', () => {
    expect(Object.keys(DATA_REQUEST_STATUS_VARIANTS).sort()).toEqual(
      ['AWAITING_VERIFICATION', 'DONE', 'IN_PROGRESS', 'RECEIVED', 'REFUSED'].sort(),
    );
  });

  it('shows a value outside the map in the neutral badge with the text received', () => {
    render(<DataRequestStatusBadge status={'ARCHIVED' as DataRequestStatus} testId="s" />);

    const badge = screen.getByTestId('s');
    expect(badge).toHaveClass('bg-badge-neutral-bg');
    expect(badge).toHaveTextContent('ARCHIVED');
    expect(dataRequestStatusVariant('ARCHIVED')).toBe('neutral');
  });

  it('renders no test id when none is given', () => {
    const { container } = render(<DataRequestStatusBadge status="DONE" />);

    expect(container.querySelector('[data-testid]')).toBeNull();
    expect(container).toHaveTextContent('Concluído');
  });
});
