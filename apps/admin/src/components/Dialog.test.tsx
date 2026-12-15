import { act, fireEvent, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useRef, useState } from 'react';
import { Dialog } from '@/components/Dialog';
import { AdminActionDialog } from '@/features/real/components/AdminActionDialog';
import type { AdminActionState } from '@/features/real/hooks/useAdminAction';

/**
 * 261206-frontend-redesign U4 (BR4.9, decision Q1; US4.3, AC4.3.1): the two dialogs of the admin with Radix inside keep
 * their props, title, role and data-testid: the title is the accessible name, the first focus is the first control
 * (Cancelar in the REAL actions), Esc closes without effect, a click outside never closes, and the focus goes back to
 * the opener.
 */
function DialogHarness({ onClose = jest.fn() }: { onClose?: () => void }) {
  const opener = useRef<HTMLButtonElement>(null);
  const [open, setOpen] = useState(false);
  return (
    <>
      <button ref={opener} type="button" onClick={() => setOpen(true)}>
        Emitir convite
      </button>
      {open ? (
        <Dialog
          title="Emitir convite"
          testId="sample-dialog"
          returnFocusTo={opener.current}
          onClose={() => {
            onClose();
            setOpen(false);
          }}
        >
          <label htmlFor="sample-field">Locatário</label>
          <input id="sample-field" data-testid="sample-field" />
          <button type="button" onClick={() => setOpen(false)}>
            Cancelar
          </button>
        </Dialog>
      ) : null}
    </>
  );
}

async function openDialog() {
  await userEvent.click(screen.getByRole('button', { name: 'Emitir convite' }));
}

describe('Dialog of the admin (Radix Dialog inside)', () => {
  it('is a modal dialog named by its title, with the data-testid of the screen', async () => {
    render(<DialogHarness />);
    await openDialog();

    const dialog = screen.getByRole('dialog', { name: 'Emitir convite' });
    expect(dialog).toHaveAttribute('data-testid', 'sample-dialog');
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(dialog).toHaveAttribute('data-state', 'open');
  });

  it('puts the first focus on the first control of the dialog', async () => {
    render(<DialogHarness />);
    await openDialog();

    expect(screen.getByTestId('sample-field')).toHaveFocus();
  });

  it('keeps the focus inside while Tab passes the last control', async () => {
    render(<DialogHarness />);
    await openDialog();

    await userEvent.tab();
    await userEvent.tab();
    expect(screen.getByRole('dialog')).toContainElement(document.activeElement as HTMLElement);
  });

  it('closes with Esc, calls onClose once and returns the focus to the opener', async () => {
    const onClose = jest.fn();
    render(<DialogHarness onClose={onClose} />);
    await openDialog();

    await userEvent.keyboard('{Escape}');
    await act(async () => new Promise((resolve) => setTimeout(resolve, 0)));

    expect(onClose).toHaveBeenCalledTimes(1);
    expect(screen.queryByRole('dialog')).toBeNull();
    expect(screen.getByRole('button', { name: 'Emitir convite' })).toHaveFocus();
  });

  it('a click outside never closes it, so what was typed is kept', async () => {
    const onClose = jest.fn();
    render(<DialogHarness onClose={onClose} />);
    await openDialog();
    await userEvent.type(screen.getByTestId('sample-field'), 'beta');

    fireEvent.pointerDown(document.body);
    fireEvent.mouseDown(document.body);
    fireEvent.click(document.body);

    expect(onClose).not.toHaveBeenCalled();
    expect(screen.getByTestId('sample-field')).toHaveValue('beta');
  });

  it('returns the focus when the screen closes it with its own button', async () => {
    render(<DialogHarness />);
    await openDialog();

    await userEvent.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(screen.queryByRole('dialog')).toBeNull();
    expect(screen.getByRole('button', { name: 'Emitir convite' })).toHaveFocus();
  });
});

function ActionHarness({
  state = { kind: 'idle' },
  onClose = jest.fn(),
}: {
  state?: AdminActionState<unknown>;
  onClose?: () => void;
}) {
  const opener = useRef<HTMLButtonElement>(null);
  const [open, setOpen] = useState(false);
  return (
    <>
      <button ref={opener} type="button" onClick={() => setOpen(true)}>
        Revogar
      </button>
      {open ? (
        <AdminActionDialog
          title="Revogar a liberação"
          effect="A pessoa deixa de operar no REAL."
          testId="sample-action"
          state={state}
          returnFocusTo={opener.current}
          onSubmit={jest.fn()}
          onClose={() => {
            onClose();
            setOpen(false);
          }}
        />
      ) : null}
    </>
  );
}

describe('AdminActionDialog (Radix AlertDialog inside)', () => {
  it('is an alertdialog named by its title and described by its effect', async () => {
    render(<ActionHarness />);
    await userEvent.click(screen.getByRole('button', { name: 'Revogar' }));

    const dialog = screen.getByRole('alertdialog', { name: 'Revogar a liberação' });
    expect(dialog).toHaveAttribute('data-testid', 'sample-action');
    expect(dialog).toHaveAccessibleDescription('A pessoa deixa de operar no REAL.');
  });

  it('puts the first focus on Cancelar', async () => {
    render(<ActionHarness />);
    await userEvent.click(screen.getByRole('button', { name: 'Revogar' }));

    expect(screen.getByTestId('sample-action-cancel')).toHaveFocus();
  });

  it('closes with Esc without any call and returns the focus to the opener', async () => {
    const onClose = jest.fn();
    render(<ActionHarness onClose={onClose} />);
    await userEvent.click(screen.getByRole('button', { name: 'Revogar' }));

    await userEvent.keyboard('{Escape}');

    expect(onClose).toHaveBeenCalledTimes(1);
    expect(screen.queryByRole('alertdialog')).toBeNull();
    expect(screen.getByRole('button', { name: 'Revogar' })).toHaveFocus();
  });

  it('ignores Esc and a click outside while sending', async () => {
    const onClose = jest.fn();
    render(<ActionHarness state={{ kind: 'sending' }} onClose={onClose} />);
    await userEvent.click(screen.getByRole('button', { name: 'Revogar' }));

    await userEvent.keyboard('{Escape}');
    fireEvent.pointerDown(document.body);

    expect(onClose).not.toHaveBeenCalled();
    expect(screen.getByRole('alertdialog')).toBeInTheDocument();
    expect(screen.getByTestId('sample-action-submit')).toBeDisabled();
  });

  it('a click outside never closes it when idle either', async () => {
    const onClose = jest.fn();
    render(<ActionHarness onClose={onClose} />);
    await userEvent.click(screen.getByRole('button', { name: 'Revogar' }));

    fireEvent.pointerDown(document.body);
    fireEvent.click(document.body);

    expect(onClose).not.toHaveBeenCalled();
    expect(screen.getByRole('alertdialog')).toBeInTheDocument();
  });
});

describe('Dialog describedBy (261213-canvas-fidelity U5, NFR15.7)', () => {
  it('points aria-describedby of the content at the id it receives', () => {
    render(
      <Dialog title="Anonimizar conta" testId="d" onClose={jest.fn()} describedBy="d-note">
        <p id="d-note">A anonimização não pode ser desfeita.</p>
      </Dialog>,
    );
    const dialog = screen.getByRole('dialog');
    expect(dialog).toHaveAttribute('aria-describedby', 'd-note');
    expect(dialog).toHaveAccessibleDescription('A anonimização não pode ser desfeita.');
  });

  it('keeps aria-describedby absent without describedBy', () => {
    render(
      <Dialog title="Emitir convite" testId="d" onClose={jest.fn()}>
        <p>Texto</p>
      </Dialog>,
    );
    expect(screen.getByRole('dialog')).not.toHaveAttribute('aria-describedby');
  });
});
