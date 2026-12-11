import { act, render, screen } from '@testing-library/react';
import Link from 'next/link';
import userEvent from '@testing-library/user-event';
import { useState } from 'react';
import {
  AlertDialog,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog';
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog';
import { Sheet, SheetClose, SheetContent, SheetTitle, SheetTrigger } from '@/components/ui/sheet';

/**
 * 261206-frontend-redesign U1 (C2; BR1.7, BR1.13, BR1.21; AC1.3.3, AC5.1.5): Dialog, AlertDialog and Sheet of the UI
 * kit: named by their title, focus inside while open, Esc closes, and the focus returns to the opener. jsdom has no
 * layout, so the scroll lock and its nonce are proved by the CSP spec in the browser (e2e/csp-radix).
 */
function DialogSample() {
  return (
    <Dialog>
      <DialogTrigger>Abrir</DialogTrigger>
      <DialogContent aria-describedby={undefined} data-testid="d">
        <DialogHeader>
          <DialogTitle>Enviar feedback</DialogTitle>
        </DialogHeader>
        <input aria-label="Texto" />
        <DialogFooter>
          <DialogClose>Cancelar</DialogClose>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

describe('Dialog', () => {
  it('opens from its trigger, named by its title, and moves the focus inside', async () => {
    render(<DialogSample />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir' }));

    const dialog = screen.getByRole('dialog', { name: 'Enviar feedback' });
    expect(dialog).toHaveAttribute('data-testid', 'd');
    expect(dialog).toContainElement(document.activeElement as HTMLElement);
  });

  it('keeps the focus inside when Tab passes the last element', async () => {
    render(<DialogSample />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir' }));

    await userEvent.tab();
    await userEvent.tab();
    await userEvent.tab();
    expect(screen.getByRole('dialog')).toContainElement(document.activeElement as HTMLElement);
  });

  it('closes with Esc and returns the focus to the trigger', async () => {
    render(<DialogSample />);
    const trigger = screen.getByRole('button', { name: 'Abrir' });
    await userEvent.click(trigger);

    await userEvent.keyboard('{Escape}');
    await act(async () => new Promise((resolve) => setTimeout(resolve, 0)));
    expect(screen.queryByRole('dialog')).toBeNull();
    expect(trigger).toHaveFocus();
  });

  it('closes with its own Cancelar button', async () => {
    render(<DialogSample />);
    await userEvent.click(screen.getByRole('button', { name: 'Abrir' }));

    await userEvent.click(screen.getByRole('button', { name: 'Cancelar' }));
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it('links a description when the screen gives one', async () => {
    render(
      <Dialog defaultOpen>
        <DialogContent>
          <DialogTitle>Título</DialogTitle>
          <DialogDescription>Visível só para a equipe.</DialogDescription>
        </DialogContent>
      </Dialog>,
    );

    expect(screen.getByRole('dialog')).toHaveAccessibleDescription('Visível só para a equipe.');
  });

  it('carries the classes of the motion of at most 200 ms (BR1.22)', () => {
    render(
      <Dialog defaultOpen>
        <DialogContent aria-describedby={undefined}>
          <DialogTitle>Título</DialogTitle>
        </DialogContent>
      </Dialog>,
    );

    expect(screen.getByRole('dialog')).toHaveClass('data-[state=open]:animate-dialog-in');
    expect(screen.getByRole('dialog')).toHaveAttribute('data-state', 'open');
  });

  // 261210-restyle-v2 U4 (BR2.2; AC4.2.4): the overlay takes --overlay of the theme, never a loose black.
  it('puts the overlay of the theme behind the dialog', () => {
    render(
      <Dialog defaultOpen>
        <DialogContent aria-describedby={undefined}>
          <DialogTitle>Título</DialogTitle>
        </DialogContent>
      </Dialog>,
    );

    const overlay = document.querySelector('[data-slot="dialog-overlay"]');
    expect(overlay).toHaveClass('bg-overlay');
    expect(overlay?.className).not.toMatch(/bg-black/);
  });
});

describe('AlertDialog', () => {
  function Sample({ onCancel }: { onCancel: () => void }) {
    const [open, setOpen] = useState(true);
    return (
      <AlertDialog
        open={open}
        onOpenChange={(next) => {
          setOpen(next);
          if (!next) onCancel();
        }}
      >
        <AlertDialogContent>
          <AlertDialogTitle>Confirmar saque</AlertDialogTitle>
          <AlertDialogDescription>0,5 SOL para a carteira principal.</AlertDialogDescription>
          <AlertDialogCancel>Cancelar</AlertDialogCancel>
        </AlertDialogContent>
      </AlertDialog>
    );
  }

  it('is an alertdialog named by its title and described by its text', () => {
    render(<Sample onCancel={jest.fn()} />);

    const dialog = screen.getByRole('alertdialog', { name: 'Confirmar saque' });
    expect(dialog).toHaveAccessibleDescription('0,5 SOL para a carteira principal.');
  });

  it('puts the first focus on Cancelar and closes with Esc', async () => {
    const onCancel = jest.fn();
    render(<Sample onCancel={onCancel} />);

    expect(screen.getByRole('button', { name: 'Cancelar' })).toHaveFocus();
    await userEvent.keyboard('{Escape}');
    expect(onCancel).toHaveBeenCalledTimes(1);
    expect(screen.queryByRole('alertdialog')).toBeNull();
  });
});

describe('Sheet', () => {
  function SheetSample() {
    return (
      <Sheet>
        <SheetTrigger>Menu</SheetTrigger>
        <SheetContent aria-describedby={undefined} data-testid="sheet">
          <SheetTitle>Navegação</SheetTitle>
          <Link href="/">Painel</Link>
          <Link href="/scanner">Scanner</Link>
          <SheetClose>Fechar</SheetClose>
        </SheetContent>
      </Sheet>
    );
  }

  it('opens from the left with the focus inside (Radix skips links; the shell moves it to the first item)', async () => {
    render(<SheetSample />);
    await userEvent.click(screen.getByRole('button', { name: 'Menu' }));

    const sheet = screen.getByRole('dialog', { name: 'Navegação' });
    expect(sheet).toHaveClass('left-0', 'data-[state=open]:animate-sheet-in');
    expect(sheet).toContainElement(document.activeElement as HTMLElement);
  });

  it('traps the focus: Tab from the last item goes back to the first', async () => {
    render(<SheetSample />);
    await userEvent.click(screen.getByRole('button', { name: 'Menu' }));
    screen.getByRole('button', { name: 'Fechar' }).focus();

    await userEvent.tab();
    expect(screen.getByRole('link', { name: 'Painel' })).toHaveFocus();
    await userEvent.tab({ shift: true });
    expect(screen.getByRole('button', { name: 'Fechar' })).toHaveFocus();
  });

  it('closes with Esc and returns the focus to the menu button', async () => {
    render(<SheetSample />);
    const trigger = screen.getByRole('button', { name: 'Menu' });
    await userEvent.click(trigger);

    await userEvent.keyboard('{Escape}');
    await act(async () => new Promise((resolve) => setTimeout(resolve, 0)));
    expect(screen.queryByTestId('sheet')).toBeNull();
    expect(trigger).toHaveFocus();
  });
});
