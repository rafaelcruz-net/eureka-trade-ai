import { fireEvent, render, screen } from '@testing-library/react';
import {
  CanvasDialog,
  CanvasDialogClose,
  CanvasDialogContent,
  CanvasDialogDescription,
  CanvasDialogFooter,
  CanvasDialogTitle,
} from '@/components/ui/canvas-dialog';

/**
 * 261216-web-canvas-fidelity U3, Step 11 (BR3.13; NFR1.2; board WebRealModo): the dialog of the canvas, only in
 * apps/web. The scroll lock and its nonce are proved in the browser by the CSP specs, as for the dialog of the kit.
 */
function renderDialog(onOpenChange = jest.fn(), portal = false) {
  render(
    <CanvasDialog open onOpenChange={onOpenChange}>
      <CanvasDialogContent portal={portal} data-testid="dialog">
        <CanvasDialogTitle>Excluir o bot?</CanvasDialogTitle>
        <CanvasDialogDescription>O histórico do bot continua no P&amp;L.</CanvasDialogDescription>
        <CanvasDialogFooter data-testid="footer">
          <CanvasDialogClose asChild>
            <button type="button">Cancelar</button>
          </CanvasDialogClose>
          <button type="button">Excluir</button>
        </CanvasDialogFooter>
      </CanvasDialogContent>
    </CanvasDialog>,
  );
  return onOpenChange;
}

describe('CanvasDialog', () => {
  it('is a dialog named by its title and described by its description', () => {
    renderDialog();

    const dialog = screen.getByRole('dialog', { name: 'Excluir o bot?' });
    expect(dialog).toBe(screen.getByTestId('dialog'));
    expect(dialog).toHaveAccessibleDescription('O histórico do bot continua no P&L.');
  });

  it('has the look of the board: radius 24, 28 px and the shadow of the theme, never a default shadow', () => {
    renderDialog();

    const dialog = screen.getByTestId('dialog');
    expect(dialog).toHaveClass('rounded-xl', 'p-7', 'shadow-(--shadow-dialog)', 'bg-card');
    expect(dialog.className).not.toMatch(/\bshadow-(sm|md|lg|xl)\b/);
  });

  it('has the title in 20 px 700 and the buttons at the end', () => {
    renderDialog();

    expect(screen.getByRole('heading', { name: 'Excluir o bot?' })).toHaveClass(
      'text-[1.25rem]',
      'font-bold',
    );
    expect(screen.getByTestId('footer')).toHaveClass('justify-end', 'gap-2.5');
  });

  it('closes with its own "Cancelar" and with Esc', () => {
    const onOpenChange = renderDialog();

    fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));
    expect(onOpenChange).toHaveBeenCalledWith(false);

    onOpenChange.mockClear();
    fireEvent.keyDown(screen.getByTestId('dialog'), { key: 'Escape' });
    expect(onOpenChange).toHaveBeenCalledWith(false);
  });

  it('renders the overlay of the theme', () => {
    renderDialog();

    expect(document.querySelector('[data-slot="dialog-overlay"]')).toHaveClass('bg-overlay');
  });

  it('renders no style attribute inside the dialog, also in a portal', () => {
    renderDialog(jest.fn(), true);

    // Radix sets the pointer events of the layer itself through the CSSOM after the mount, as on every dialog of the
    // kit (allowed by the strict CSP, e2e/csp-radix); nothing of the canvas dialog writes a style.
    expect(screen.getByTestId('dialog').querySelector('[style]')).toBeNull();
    expect(screen.getByTestId('dialog').getAttribute('style') ?? '').not.toMatch(
      /shadow|radius|padding|color/,
    );
  });
});
