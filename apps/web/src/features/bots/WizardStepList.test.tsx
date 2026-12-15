import { render, screen, within } from '@testing-library/react';
import { botMessages } from '@/features/bots/messages';
import { WizardStepList } from '@/features/bots/WizardStepList';

const text = botMessages.wizard;

/** 261213-canvas-fidelity U3 (BR2.1, BR3.1; WebBotNovo): the list "Etapas" of the creation and of the wizard. */
describe('WizardStepList', () => {
  it('lists the five steps of a PAPER bot in order', () => {
    render(<WizardStepList steps={text.paperSteps} current={1} label={text.stepListLabel} />);

    const items = within(screen.getByRole('list', { name: 'Etapas' })).getAllByRole('listitem');
    expect(items.map((item) => item.textContent)).toEqual([
      '1Estratégia',
      '2Seleção de tokens',
      '3Saldo virtual',
      '4Limites',
      '5Revisão',
    ]);
  });

  it('lists the five steps of a REAL bot in order', () => {
    render(<WizardStepList steps={text.realSteps} current={3} label={text.stepListLabel} />);

    const items = screen.getAllByRole('listitem');
    expect(items.map((item) => item.textContent)).toEqual([
      '1Estratégia',
      '2Seleção de tokens',
      '3Limites REAL da conta',
      '4Revisão',
      '5Início',
    ]);
  });

  it('marks only the current step with aria-current="step"', () => {
    render(<WizardStepList steps={text.paperSteps} current={4} label={text.stepListLabel} />);

    const items = screen.getAllByRole('listitem');
    expect(items.filter((item) => item.getAttribute('aria-current') === 'step')).toEqual([
      items[3],
    ]);
    expect(items[3]).toHaveTextContent('Limites');
  });

  it('hides the numbers from screen readers, so the name of each item is its text', () => {
    render(<WizardStepList steps={text.paperSteps} current={2} label={text.stepListLabel} />);

    for (const item of screen.getAllByRole('listitem')) {
      const number = item.querySelector('span');
      expect(number).toHaveAttribute('aria-hidden', 'true');
    }
  });

  it('is an ordered list named by the catalogue, with no style attribute', () => {
    const { container } = render(
      <WizardStepList steps={text.paperSteps} current={5} label={text.stepListLabel} />,
    );

    expect(screen.getByRole('list', { name: text.stepListLabel }).tagName).toBe('OL');
    expect(container.querySelector('[style]')).toBeNull();
  });
});
