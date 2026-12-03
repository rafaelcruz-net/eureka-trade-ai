import { act, fireEvent, render, screen } from '@testing-library/react';
import { ApiError } from '@/lib/api/client';
import { UNDO_VISIBLE_MS, UndoToast } from '@/features/bots/UndoToast';

beforeEach(() => jest.useFakeTimers());
afterEach(() => jest.useRealTimers());

function renderToast(onUndo: () => Promise<void> = jest.fn(async () => undefined)) {
  const onDismiss = jest.fn();
  const view = render(<UndoToast name="Meu bot" onUndo={onUndo} onDismiss={onDismiss} />);
  return { onDismiss, onUndo, view };
}

describe('UndoToast (261201-bot-delete-discovery U2, M7; BR7.2)', () => {
  it('says the name in a status region and takes the focus on "Desfazer"', () => {
    renderToast();

    expect(screen.getByRole('status')).toHaveTextContent('“Meu bot” foi excluído.');
    expect(screen.getByRole('button', { name: 'Desfazer' })).toHaveFocus();
  });

  it('closes by itself after 10 s without focus nor mouse on it', () => {
    const { onDismiss } = renderToast();
    act(() => {
      (document.activeElement as HTMLElement).blur();
    });

    act(() => jest.advanceTimersByTime(UNDO_VISIBLE_MS - 1));
    expect(onDismiss).not.toHaveBeenCalled();
    act(() => jest.advanceTimersByTime(1));

    expect(onDismiss).toHaveBeenCalledTimes(1);
  });

  it('pauses its count while the mouse is on it and goes on when it leaves', () => {
    const { onDismiss } = renderToast();
    act(() => {
      (document.activeElement as HTMLElement).blur();
    });
    act(() => jest.advanceTimersByTime(4_000));

    fireEvent.mouseEnter(screen.getByTestId('bots-undo-toast'));
    act(() => jest.advanceTimersByTime(60_000));
    expect(onDismiss).not.toHaveBeenCalled();
    expect(screen.getByTestId('bots-undo-toast')).toHaveAttribute('data-paused', 'true');

    fireEvent.mouseLeave(screen.getByTestId('bots-undo-toast'));
    act(() => jest.advanceTimersByTime(5_999));
    expect(onDismiss).not.toHaveBeenCalled();
    act(() => jest.advanceTimersByTime(1));
    expect(onDismiss).toHaveBeenCalledTimes(1);
  });

  it('pauses while the focus is inside it', () => {
    const { onDismiss } = renderToast();

    act(() => jest.advanceTimersByTime(30_000));

    expect(onDismiss).not.toHaveBeenCalled();
  });

  it('"Desfazer" calls the undo and says the bot is back', async () => {
    const onUndo = jest.fn(async () => undefined);
    renderToast(onUndo);

    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: 'Desfazer' }));
    });

    expect(onUndo).toHaveBeenCalledTimes(1);
    expect(screen.getByTestId('bots-undo-message')).toHaveTextContent(
      '“Meu bot” voltou para a sua lista.',
    );
  });

  it('a late undo says "Não foi possível desfazer: o tempo acabou."', async () => {
    renderToast(
      jest.fn(async () => {
        throw new ApiError(409, 'UNDO_WINDOW_EXPIRED');
      }),
    );

    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: 'Desfazer' }));
    });

    expect(screen.getByTestId('bots-undo-message')).toHaveTextContent(
      'Não foi possível desfazer: o tempo acabou.',
    );
  });

  it('another failure of the undo says to try again, and the notice can be closed', async () => {
    const { onDismiss } = renderToast(
      jest.fn(async () => {
        throw new ApiError(503, 'SERVICE_UNAVAILABLE');
      }),
    );

    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: 'Desfazer' }));
    });
    fireEvent.click(screen.getByTestId('bots-undo-close'));

    expect(screen.getByTestId('bots-undo-message')).toHaveTextContent(
      'Não foi possível desfazer agora. Tente de novo.',
    );
    expect(onDismiss).toHaveBeenCalledTimes(1);
  });
});
