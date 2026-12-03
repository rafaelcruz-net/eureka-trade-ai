import { render, screen } from '@testing-library/react';
import { BotNotFound } from '@/features/bots/BotNotFound';

describe('BotNotFound (261201-bot-delete-discovery U2, M11; BR7.4)', () => {
  it('shows only the sentences and the way back to the list, in an alert', () => {
    render(<BotNotFound />);

    const alert = screen.getByRole('alert');
    expect(alert).toHaveTextContent('Bot não encontrado.');
    expect(alert).toHaveTextContent('Ele pode ter sido excluído.');
    expect(screen.getByRole('link', { name: 'Ver meus bots' })).toHaveAttribute('href', '/bots');
  });

  it('never shows a data of the bot: only the title, the sentence and the link', () => {
    render(<BotNotFound />);

    expect(screen.getByTestId('bot-not-found').textContent).toBe(
      'Bot não encontrado.Ele pode ter sido excluído.Ver meus bots',
    );
  });
});
