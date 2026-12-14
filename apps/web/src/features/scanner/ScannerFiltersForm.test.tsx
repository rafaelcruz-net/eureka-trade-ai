import { createEvent, fireEvent, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { messages } from '@/lib/i18n/messages';
import type { FilterState } from '@/features/scanner/filters';
import { ScannerFiltersForm } from '@/features/scanner/ScannerFiltersForm';
import { sourceStatus } from '@/features/scanner/fixtures';

const text = messages.scanner.filters;

function renderForm(state: FilterState = { filters: {}, sort: 'AGE' }, search = '') {
  const onApply = jest.fn();
  render(
    <ScannerFiltersForm
      state={state}
      search={search}
      sources={[sourceStatus('OK')]}
      serverErrors={{}}
      onApply={onApply}
    />,
  );
  return { onApply };
}

/** 261213-canvas-fidelity U2 (BR2.1 to BR2.3, BR3.2 to BR3.4; NFR8.14 R-02). */
describe('scanner filters form', () => {
  it('"Buscar token" is the first field, a native search field without name, labelled and with its help', () => {
    renderForm();

    const field = screen.getByLabelText(text.search);
    expect(field).toBe(screen.getByTestId('scanner-filter-search'));
    expect(field).toHaveAttribute('type', 'search');
    expect(field).not.toHaveAttribute('name');
    expect(field).not.toHaveAttribute('maxlength');
    expect(field).toHaveAccessibleDescription(text.searchHelp);
    expect(screen.getByTestId('scanner-filters').querySelector('input, select')).toBe(field);
  });

  it('in view: search, "Liquidez mínima (US$)", "Ordenar por", "Mais filtros" and "Aplicar"; the other 6 fields hidden', () => {
    renderForm();

    expect(screen.getByLabelText(text.minLiquidity)).toBeVisible();
    expect(screen.getByLabelText(text.sort)).toBeVisible();
    expect(screen.getByTestId('scanner-filters-apply')).toHaveTextContent(text.apply);
    const more = screen.getByTestId('scanner-more-filters');
    expect(more).toHaveAttribute('aria-expanded', 'false');
    const block = document.getElementById(more.getAttribute('aria-controls') ?? '');
    expect(block).toHaveAttribute('hidden');
    for (const id of [
      'scanner-filter-age',
      'scanner-filter-minVolume24h',
      'scanner-filter-minHolders',
      'scanner-filter-maxRiskScore',
      'scanner-filter-source',
      'scanner-order',
    ]) {
      expect(block).toContainElement(screen.getByTestId(id));
    }
    expect(
      Array.from(screen.getByTestId('scanner-sort').querySelectorAll('option')).map((o) => o.value),
    ).toEqual(['AGE', 'LIQUIDITY', 'VOLUME_24H', 'HOLDERS', 'RISK_SCORE']);
  });

  it('"Mais filtros" opens and closes by the keyboard and keeps the focus on the button', async () => {
    renderForm();
    const more = screen.getByTestId('scanner-more-filters');

    more.focus();
    await userEvent.keyboard('{Enter}');
    expect(more).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByTestId('scanner-more-filters-block')).not.toHaveAttribute('hidden');
    expect(more).toHaveFocus();
    await userEvent.keyboard(' ');
    expect(more).toHaveAttribute('aria-expanded', 'false');
    expect(more).toHaveFocus();
  });

  it('starts open when one of its fields comes with the address', () => {
    renderForm({ filters: { minHolders: '200' }, sort: 'AGE' });

    expect(screen.getByTestId('scanner-more-filters')).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByTestId('scanner-filter-minHolders')).toHaveValue('200');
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
    expect(onApply).toHaveBeenCalledWith({ filters: {}, sort: 'AGE', order: undefined }, 'bonk');
  });

  it('typing reads nothing; Enter applies the whole form with the trimmed term', async () => {
    const { onApply } = renderForm({ filters: {}, sort: 'AGE' }, 'old');

    const field = screen.getByTestId('scanner-filter-search');
    expect(field).toHaveValue('old');
    await userEvent.clear(field);
    await userEvent.type(field, '  pe ');
    expect(onApply).not.toHaveBeenCalled();
    await userEvent.type(screen.getByTestId('scanner-filter-minLiquidity'), '5{Enter}');

    expect(onApply).toHaveBeenCalledWith(
      { filters: { minLiquidity: '5' }, sort: 'AGE', order: undefined },
      'pe',
    );
  });

  it('a term refused here shows the error under the field, focuses it and applies nothing', async () => {
    const { onApply } = renderForm();
    const field = screen.getByTestId('scanner-filter-search');

    await userEvent.type(field, 'x'.repeat(45));
    await userEvent.click(screen.getByTestId('scanner-filters-apply'));

    expect(screen.getByTestId('scanner-filter-search-error')).toHaveTextContent(text.invalidSearch);
    expect(field).toHaveAttribute('aria-invalid', 'true');
    expect(field).toHaveFocus();
    expect(onApply).not.toHaveBeenCalled();
  });

  it('an invalid field of "Mais filtros" opens the block, shows its error and takes the focus', async () => {
    const { onApply } = renderForm();
    const more = screen.getByTestId('scanner-more-filters');

    await userEvent.click(more);
    await userEvent.type(screen.getByTestId('scanner-filter-minHolders'), 'abc');
    await userEvent.click(more);
    expect(more).toHaveAttribute('aria-expanded', 'false');
    await userEvent.click(screen.getByTestId('scanner-filters-apply'));

    expect(more).toHaveAttribute('aria-expanded', 'true');
    const holders = screen.getByTestId('scanner-filter-minHolders');
    expect(holders).toBeVisible();
    expect(holders).toHaveAttribute('aria-invalid', 'true');
    await screen.findByTestId('scanner-filter-minHolders');
    await new Promise((resolve) => setTimeout(resolve, 0));
    expect(holders).toHaveFocus();
    expect(onApply).not.toHaveBeenCalled();
  });

  it('a term refused by the API shows the error of the catalog under the field', () => {
    render(
      <ScannerFiltersForm
        state={{ filters: {}, sort: 'AGE' }}
        search="bo"
        sources={[]}
        serverErrors={{}}
        searchError={text.invalidSearch}
        onApply={jest.fn()}
      />,
    );

    expect(screen.getByTestId('scanner-filter-search-error')).toHaveTextContent(text.invalidSearch);
    expect(screen.getByTestId('scanner-filter-search')).toHaveAttribute('aria-invalid', 'true');
  });

  it('has no inline style', () => {
    renderForm({ filters: { maxAgeMinutes: '7' }, sort: 'AGE' });

    expect(screen.getByTestId('scanner-filter-maxAgeMinutes')).toBeInTheDocument();
    expect(document.querySelector('[style]')).toBeNull();
  });
});
