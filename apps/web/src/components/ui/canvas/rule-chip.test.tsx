import { render, screen } from '@testing-library/react';
import { RuleChip, ruleChipListClasses } from '@/components/ui/canvas/rule-chip';

/** 261216-web-canvas-fidelity U3, Step 11 (BR3.12; board WebBot "Filtros em uso"): the chip of a rule. */
function renderList() {
  return render(
    <ul aria-label="Regras" className={ruleChipListClasses}>
      <RuleChip>Liquidez mínima (US$): pelo menos 10.000</RuleChip>
      <RuleChip data-testid="holders">Holders mínimos: pelo menos 300</RuleChip>
    </ul>,
  );
}

describe('RuleChip', () => {
  it('is an item of the list of the screen', () => {
    renderList();

    expect(screen.getAllByRole('listitem').map((item) => item.textContent)).toEqual([
      'Liquidez mínima (US$): pelo menos 10.000',
      'Holders mínimos: pelo menos 300',
    ]);
  });

  it('is drawn on the chip surface with radius 12 and 10 px 12 px', () => {
    renderList();

    expect(screen.getByTestId('holders')).toHaveClass('bg-muted', 'rounded-md', 'px-3', 'py-2.5');
  });

  it('lets the screen add its classes', () => {
    render(
      <ul>
        <RuleChip className="font-semibold">x</RuleChip>
      </ul>,
    );

    expect(screen.getByRole('listitem')).toHaveClass('font-semibold', 'bg-muted');
  });

  it('gives the list the gap of 8 px and no bullets', () => {
    expect(ruleChipListClasses).toContain('gap-2');
    expect(ruleChipListClasses).toContain('list-none');
  });

  it('renders no style attribute', () => {
    const { container } = renderList();

    expect(container.querySelector('[style]')).toBeNull();
  });
});
