import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { messages } from '@/lib/i18n/messages';
import { known, MINT_A, MINT_B, row, unknown } from '@/features/scanner/fixtures';
import { rowKey, ScannerTable } from '@/features/scanner/ScannerTable';

const text = messages.scanner;

/** 261213-canvas-fidelity U2 (BR3.1, BR3.5, BR3.6, BR4.3). */
describe('scanner table', () => {
  it('has the 7 columns of the canvas, in its order', () => {
    render(<ScannerTable rows={[row(MINT_A)]} selected={null} onSelect={jest.fn()} />);

    expect(screen.getAllByRole('columnheader').map((header) => header.textContent)).toEqual([
      'Token',
      'Preço',
      '24h',
      'Tendência',
      'Volume 24h',
      'Liquidez',
      'Cobertura',
    ]);
    expect(screen.queryByTestId(`scanner-holders-${MINT_A}`)).toBeNull();
    expect(screen.queryByTestId(`scanner-age-${MINT_A}`)).toBeNull();
    expect(screen.queryByTestId(`scanner-risk-${MINT_A}`)).toBeNull();
  });

  it('shows a missing value as "desconhecido" with the status UNKNOWN, never 0', () => {
    render(
      <ScannerTable
        rows={[row(MINT_A, { liquidity: unknown, volume24h: known('0') })]}
        selected={null}
        onSelect={jest.fn()}
      />,
    );

    const liquidity = screen.getByTestId(`scanner-liquidity-${MINT_A}`);
    expect(liquidity).toHaveAttribute('data-status', 'UNKNOWN');
    expect(liquidity).toHaveTextContent('desconhecido');
    expect(liquidity).not.toHaveTextContent(/\b0\b/);
    expect(screen.getByTestId(`scanner-volume-${MINT_A}`)).toHaveTextContent('0');
  });

  it('keeps the native table markup inside its own scroll region', () => {
    render(<ScannerTable rows={[row(MINT_A), row(MINT_B)]} selected={null} onSelect={jest.fn()} />);

    const region = screen.getByRole('region', { name: text.tableLabel });
    const table = within(region).getByRole('table');
    expect(table.querySelector('tbody')?.querySelectorAll('tr')).toHaveLength(2);
    expect(within(table).getAllByRole('cell').length).toBeGreaterThan(0);
  });

  it('marks the chosen row and chooses by click or by the symbol button', async () => {
    const onSelect = jest.fn();
    render(
      <ScannerTable
        rows={[row(MINT_A), row(MINT_B)]}
        selected={rowKey(row(MINT_B))}
        onSelect={onSelect}
      />,
    );

    expect(screen.getByTestId(`scanner-row-${MINT_B}`)).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByTestId(`scanner-row-${MINT_A}`)).toHaveAttribute('aria-selected', 'false');
    await userEvent.click(screen.getByTestId(`scanner-row-select-${MINT_A}`));
    await userEvent.click(screen.getByTestId(`scanner-coverage-${MINT_A}`));
    expect(onSelect).toHaveBeenCalledTimes(2);
    expect(onSelect).toHaveBeenCalledWith(rowKey(row(MINT_A)));
  });

  it('has no inline style', () => {
    render(<ScannerTable rows={[row(MINT_A)]} selected={null} onSelect={jest.fn()} />);

    expect(document.querySelector('[style]')).toBeNull();
  });
});
