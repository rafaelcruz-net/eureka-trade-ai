import { render, screen } from '@testing-library/react';
import {
  ActivationSteps,
  activationStepVariants,
  stepState,
} from '@/features/real/components/ActivationSteps';
import { realMessages as text } from '@/features/real/messages';

/**
 * 261213-canvas-fidelity U4, written after the code (BR2.2; founder Q2; NFR2.1, NFR9.1, NFR10.5, NFR14.1): the rail
 * "Etapas da ativação" of WebRealAtivacao. It is rendered here with names and labels of the TEST, never the ones of the
 * catalog, to prove it shows only what it receives by property and keeps no text of its own.
 */
const STEPS = ['Alfa', 'Beta', 'Gama'] as const;
const LABEL = 'Trilho de teste';
const DONE = 'feito';
const item = (index: number, name: string) => `${index} - ${name}`;

function renderRail(current: 1 | 2 | 3) {
  return render(
    <ActivationSteps
      current={current}
      steps={STEPS}
      label={LABEL}
      doneLabel={DONE}
      stepItem={item}
    />,
  );
}

/** The three items of the rail, in order (the rail always draws the three steps). */
function items(): [HTMLLIElement, HTMLLIElement, HTMLLIElement] {
  const found = Array.from(screen.getByRole('list', { name: LABEL }).querySelectorAll('li'));
  expect(found).toHaveLength(3);
  return found as [HTMLLIElement, HTMLLIElement, HTMLLIElement];
}

describe('ActivationSteps', () => {
  it('stepState gives done before the open step, current on it and next after it', () => {
    expect([1, 2, 3].map((index) => stepState(index, 1))).toEqual(['current', 'next', 'next']);
    expect([1, 2, 3].map((index) => stepState(index, 2))).toEqual(['done', 'current', 'next']);
    expect([1, 2, 3].map((index) => stepState(index, 3))).toEqual(['done', 'done', 'current']);
  });

  it('on step 1 the open step has aria-current="step" and "N · nome", the others "N · nome"', () => {
    renderRail(1);

    const [first, second, third] = items();
    expect(first).toHaveAttribute('aria-current', 'step');
    expect(first).toHaveTextContent(/^1 - Alfa$/);
    expect(second).not.toHaveAttribute('aria-current');
    expect(second).toHaveTextContent(/^2 - Beta$/);
    expect(third).toHaveTextContent(/^3 - Gama$/);
    expect(screen.queryByText(DONE)).toBeNull();
  });

  it('on step 2 the step before it has its name and the hidden done label', () => {
    renderRail(2);

    const [first, second, third] = items();
    expect(first).not.toHaveAttribute('aria-current');
    expect(first).toHaveTextContent(/^Alfa feito$/);
    expect(first.querySelector('span.sr-only')).toHaveTextContent(DONE);
    expect(second).toHaveAttribute('aria-current', 'step');
    expect(second).toHaveTextContent(/^2 - Beta$/);
    expect(third).toHaveTextContent(/^3 - Gama$/);
  });

  it('on step 3 both steps before it are done and only the last is open', () => {
    renderRail(3);

    const [first, second, third] = items();
    expect(first.querySelector('span.sr-only')).toHaveTextContent(DONE);
    expect(second.querySelector('span.sr-only')).toHaveTextContent(DONE);
    expect(third).toHaveAttribute('aria-current', 'step');
    expect(items().filter((element) => element.hasAttribute('aria-current'))).toHaveLength(1);
  });

  it('each state takes the pair of the theme the contrast test checks: real, success or muted', () => {
    renderRail(2);

    const [done, current, next] = items();
    expect(done).toHaveClass('bg-badge-success-bg', 'text-badge-success-fg');
    expect(current).toHaveClass('bg-badge-real-bg', 'text-badge-real-fg');
    expect(next).toHaveClass('bg-muted', 'text-muted-foreground');
    for (const element of [done, current, next]) {
      expect(element).toHaveClass('rounded-full', 'font-semibold', 'text-[0.8125rem]');
    }
    expect(activationStepVariants({ state: 'current' })).toContain('bg-badge-real-bg');
  });

  it('names the list by its label and has nothing focusable, no link and no style', () => {
    const { container } = renderRail(2);

    const list = screen.getByRole('list', { name: LABEL });
    expect(list.tagName).toBe('OL');
    expect(list.querySelectorAll('a, button, input, [href], [tabindex]')).toHaveLength(0);
    expect(container.querySelectorAll('[style]')).toHaveLength(0);
  });

  it('shows only the texts it receives: none of the catalog of the REAL appears', () => {
    const { container } = renderRail(2);

    const shown = container.textContent ?? '';
    for (const name of text.activation.stepNames) {
      expect(shown).not.toContain(name);
    }
    expect(shown).not.toContain(text.activation.stepDone);
    expect(container.innerHTML).not.toContain(text.activation.stepsLabel);
    expect(shown).not.toContain('·');
  });
});
