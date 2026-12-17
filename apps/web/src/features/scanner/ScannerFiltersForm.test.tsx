import { createEvent, fireEvent, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { messages } from '@/lib/i18n/messages';
import type { FilterState } from '@/features/scanner/filters';
import { ScannerFiltersForm } from '@/features/scanner/ScannerFiltersForm';

const text = messages.scanner.filters;

function renderForm(state: FilterState = { filters: {}, sort: 'VOLUME_24H' }, search = '') {
  const onApply = jest.fn();
  render(<ScannerFiltersForm state={state} search={search} serverErrors={{}} onApply={onApply} />);
  return { onApply };
}

/**
 * 261213-canvas-fidelity U2 (BR2.1 to BR2.3; NFR8.14 R-02).
 *
 * 261216-web-canvas-fidelity U2 (BR2.10, BR2.11; Q3 and Q6, decision of the founder; board Scanner): the form of the
 * board, with the search, the minimum liquidity, the two orders of the board and "Aplicar". Adjusted: the cases of the
 * fields in view, of the submit and of the term (the order is now VOLUME_24H; the help of the search is the
 * placeholder of the board). Deleted by decision of the founder, with "Mais filtros": "'Mais filtros' opens and closes
 * by the keyboard and keeps the focus on the button", "starts open when one of its fields comes with the address" and
 * "an invalid field of 'Mais filtros' opens the block, shows its error and takes the focus".
 */
describe('scanner filters form', () => {
  it('"Buscar token" is the first field, a native search field without name, labelled, with the placeholder of the board', () => {
    renderForm();

    const field = screen.getByLabelText(text.search);
    expect(field).toBe(screen.getByTestId('scanner-filter-search'));
    expect(field).toHaveAttribute('type', 'search');
    expect(field).not.toHaveAttribute('name');
    expect(field).not.toHaveAttribute('maxlength');
    expect(field).toHaveAttribute('placeholder', 'Nome ou endereço');
    expect(screen.getByTestId('scanner-filters').querySelector('input, select')).toBe(field);
  });

  it('is the search form "Filtros" of the board with search, "Liquidez mínima (US$)", "Ordenar por" and "Aplicar" only', () => {
    renderForm();

    const form = screen.getByRole('search', { name: text.legend });
    expect(form).toBe(screen.getByTestId('scanner-filters'));
    expect(form).toHaveClass('flex', 'flex-wrap', 'items-end', 'gap-3', 'rounded-lg', 'p-4');
    expect(screen.getByLabelText(text.minLiquidity)).toBeVisible();
    expect(screen.getByLabelText(text.sort)).toBeVisible();
    expect(screen.getByTestId('scanner-filters-apply')).toHaveTextContent(text.apply);
    expect(form.querySelectorAll('input, select, button')).toHaveLength(4);
    expect(screen.queryByTestId('scanner-more-filters')).toBeNull();
    expect(screen.queryByTestId('scanner-order')).toBeNull();
  });

  it('"Ordenar por" offers only Volume 24h and Liquidez, the orders of the board the API accepts', () => {
    renderForm();

    const options = Array.from(screen.getByTestId('scanner-sort').querySelectorAll('option'));
    expect(options.map((option) => option.value)).toEqual(['VOLUME_24H', 'LIQUIDITY']);
    expect(options.map((option) => option.textContent)).toEqual(['Volume 24h', 'Liquidez']);
  });

  it('the submit cancels the native navigation with a valid and with an invalid term', () => {
    const { onApply } = renderForm();
    const form = screen.getByTestId('scanner-filters');

    fireEvent.change(screen.getByTestId('scanner-filter-search'), { target: { value: 'bonk' } });
    const valid = createEvent.submit(form);
    fireEvent(form, valid);
    fireEvent.change(screen.getByTestId('scanner-filter-search'), {
      target: { value: 'two words' },
    });
    const invalid = createEvent.submit(form);
    fireEvent(form, invalid);

    expect(valid.defaultPrevented).toBe(true);
    expect(invalid.defaultPrevented).toBe(true);
    expect(onApply).toHaveBeenCalledTimes(1);
    expect(onApply).toHaveBeenCalledWith({ filters: {}, sort: 'VOLUME_24H' }, 'bonk');
  });

  it('typing reads nothing; Enter applies the whole form with the trimmed term and the order chosen', async () => {
    const { onApply } = renderForm({ filters: {}, sort: 'VOLUME_24H' }, 'old');

    const field = screen.getByTestId('scanner-filter-search');
    expect(field).toHaveValue('old');
    await userEvent.clear(field);
    await userEvent.type(field, '  pe ');
    await userEvent.selectOptions(screen.getByTestId('scanner-sort'), 'LIQUIDITY');
    expect(onApply).not.toHaveBeenCalled();
    await userEvent.type(screen.getByTestId('scanner-filter-minLiquidity'), '5{Enter}');

    expect(onApply).toHaveBeenCalledWith(
      { filters: { minLiquidity: '5' }, sort: 'LIQUIDITY' },
      'pe',
    );
  });

  it('a term refused here shows the error under the field, focuses it and applies nothing', async () => {
    const { onApply } = renderForm();
    const field = screen.getByTestId('scanner-filter-search');

    await userEvent.type(field, 'x'.repeat(45));
    await userEvent.click(screen.getByTestId('scanner-filters-apply'));

    expect(screen.getByText(text.invalidSearch)).toBeInTheDocument();
    expect(field).toHaveAttribute('aria-invalid', 'true');
    expect(field).toHaveAccessibleDescription(text.invalidSearch);
    expect(field).toHaveFocus();
    expect(onApply).not.toHaveBeenCalled();
  });

  it('an invalid minimum liquidity shows its error under the field, takes the focus and applies nothing', async () => {
    const { onApply } = renderForm();
    const liquidity = screen.getByTestId('scanner-filter-minLiquidity');

    await userEvent.type(liquidity, 'abc');
    await userEvent.click(screen.getByTestId('scanner-filters-apply'));

    expect(liquidity).toHaveAttribute('aria-invalid', 'true');
    expect(liquidity).toHaveAccessibleDescription(text.invalidDecimal);
    expect(liquidity).toHaveFocus();
    expect(onApply).not.toHaveBeenCalled();
  });

  it('a term refused by the API shows the error of the catalog under the field', () => {
    render(
      <ScannerFiltersForm
        state={{ filters: {}, sort: 'VOLUME_24H' }}
        search="bo"
        serverErrors={{}}
        searchError={text.invalidSearch}
        onApply={jest.fn()}
      />,
    );

    expect(screen.getByTestId('scanner-filter-search')).toHaveAccessibleDescription(
      text.invalidSearch,
    );
    expect(screen.getByTestId('scanner-filter-search')).toHaveAttribute('aria-invalid', 'true');
  });

  it('has no inline style', () => {
    renderForm({ filters: { minLiquidity: '7' }, sort: 'LIQUIDITY' });

    expect(screen.getByTestId('scanner-filter-minLiquidity')).toHaveValue('7');
    expect(document.querySelector('[style]')).toBeNull();
  });
});
