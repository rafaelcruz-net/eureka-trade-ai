import { render, screen, within } from '@testing-library/react';
import { PnlModeBlock } from '@/features/pnl/PnlModeBlock';
import { PnlBotNameCell } from '@/features/pnl/PnlDeletedRow';
import { PAPER_BLOCK, PAPER_BOT_ID } from '@/features/pnl/fixtures';

function inTable(cell: React.ReactNode) {
  return render(
    <table>
      <tbody>
        <tr>{cell}</tr>
      </tbody>
    </table>,
  );
}

describe('PnlBotNameCell (261201-bot-delete-discovery U2, M8; BR6.1)', () => {
  it('a deleted bot shows "Excluído" and the date in the time zone of the person, as text, without a link', () => {
    inTable(
      <PnlBotNameCell
        name="Antigo"
        deletedAt="2026-12-03T15:30:00Z"
        timeZone="America/Sao_Paulo"
        testId="cell"
      />,
    );

    const cell = screen.getByTestId('cell');
    expect(cell).toHaveAccessibleName('Antigo, excluído');
    expect(screen.getByTestId('cell-deleted')).toHaveTextContent('Excluído 03/12/2026, 12:30:00');
    expect(within(cell).queryByRole('link')).toBeNull();
  });

  // 261210-restyle-v2 U2 (BR1.2, BR1.3): "Excluído" is the neutral badge; data-deleted stays on the cell.
  it('shows "Excluído" in the neutral badge and keeps data-deleted="true" on the cell', () => {
    inTable(
      <PnlBotNameCell
        name="Antigo"
        deletedAt="2026-12-03T15:30:00Z"
        timeZone="America/Sao_Paulo"
        testId="cell"
      />,
    );

    const badge = screen.getByTestId('cell-deleted');
    expect(badge).toHaveAttribute('data-slot', 'badge');
    expect(badge).toHaveClass('bg-badge-neutral-bg', 'text-badge-neutral-fg', 'whitespace-normal');
    expect(badge).not.toHaveAttribute('data-deleted');
    expect(screen.getByTestId('cell')).toHaveAttribute('data-deleted', 'true');
  });

  it('a bot that is not deleted shows only its name', () => {
    inTable(<PnlBotNameCell name="Ativo" timeZone="UTC" testId="cell" />);

    expect(screen.getByTestId('cell')).toHaveTextContent('Ativo');
    expect(screen.queryByTestId('cell-deleted')).toBeNull();
    expect(screen.getByTestId('cell')).not.toHaveAttribute('data-deleted');
  });

  it('the PAPER block of the P&L marks the line of a deleted bot and keeps its total', () => {
    const first = PAPER_BLOCK.bots[0];
    if (first === undefined) {
      throw new Error('the fixture has one bot');
    }
    const block = {
      ...PAPER_BLOCK,
      bots: [{ ...first, deletedAt: '2026-12-01T10:00:00Z', linkable: false }],
    };
    render(
      <PnlModeBlock
        market="PAPER"
        load={{ kind: 'ready', block }}
        onRetry={jest.fn()}
        timeZone="UTC"
      />,
    );

    const row = screen.getByTestId(`pnl-block-PAPER-bot-${PAPER_BOT_ID}`);
    expect(within(row).getByRole('rowheader')).toHaveAccessibleName('Simulado A, excluído');
    expect(within(row).getByText(/Excluído 01\/12\/2026/)).toBeInTheDocument();
    expect(within(row).queryByRole('link')).toBeNull();
    expect(screen.getByTestId(`pnl-block-PAPER-bot-total-${PAPER_BOT_ID}`)).toBeInTheDocument();
  });
});
