import { act, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { hydrateRoot, type Root } from 'react-dom/client';
import { renderToString } from 'react-dom/server';
import { FaqAccordion } from '@/features/faq/FaqAccordion';

/** 261221-site-comercial U4 (F3; US1.4 to US1.6): the questions, as they leave the build and with the script on. */
const ITEMS = [
  { question: 'First?', answer: 'Answer one.' },
  { question: 'Second?', answer: 'Answer two.' },
  { question: 'Third?', answer: 'Answer three.' },
];
const question = (name: string) => screen.getByRole('button', { name });

describe('FaqAccordion in the build', () => {
  const page = document.createElement('div');
  page.innerHTML = renderToString(<FaqAccordion items={ITEMS} />);

  it('has every answer open, and neither a button nor a sign of open and closed', () => {
    expect(page.querySelectorAll('p')).toHaveLength(3);
    expect(page.querySelectorAll('[hidden], button, [aria-expanded]')).toHaveLength(0);
    expect(page.textContent).toBe('First?Answer one.Second?Answer two.Third?Answer three.');
  });

  it('comes alive in the browser without a mismatch', () => {
    const error = jest.spyOn(console, 'error').mockImplementation(() => undefined);
    const island = page.cloneNode(true) as HTMLElement;
    let root: Root | undefined;
    act(() => {
      root = hydrateRoot(island, <FaqAccordion items={ITEMS} />);
    });
    expect(error).not.toHaveBeenCalled();
    expect(island.querySelectorAll('button')).toHaveLength(3);
    act(() => root?.unmount());
    error.mockRestore();
  });
});

describe('FaqAccordion with the script', () => {
  it('starts with only the first one open', () => {
    render(<FaqAccordion items={ITEMS} />);
    expect(question('First?')).toHaveAttribute('aria-expanded', 'true');
    expect(question('Second?')).toHaveAttribute('aria-expanded', 'false');
    expect(screen.getByText('Answer one.')).toBeVisible();
    expect(screen.getByText('Answer two.')).not.toBeVisible();
    expect(screen.getByText('Answer three.')).not.toBeVisible();
  });

  it('opens the one of `initiallyOpen`', () => {
    render(<FaqAccordion items={ITEMS} initiallyOpen={2} />);
    expect(question('Third?')).toHaveAttribute('aria-expanded', 'true');
    expect(question('First?')).toHaveAttribute('aria-expanded', 'false');
  });

  it('closes the open one when another opens, and keeps the focus in place', async () => {
    render(<FaqAccordion items={ITEMS} />);
    await userEvent.click(question('Second?'));
    expect(screen.getByText('Answer two.')).toBeVisible();
    expect(screen.getByText('Answer one.')).not.toBeVisible();
    expect(question('First?')).toHaveAttribute('aria-expanded', 'false');
    expect(question('Second?')).toHaveFocus();
  });

  it('closes the open one when it is chosen again, leaving none open', async () => {
    render(<FaqAccordion items={ITEMS} />);
    await userEvent.click(question('First?'));
    for (const { answer } of ITEMS) {
      expect(screen.getByText(answer)).not.toBeVisible();
    }
    expect(question('First?')).toHaveFocus();
  });

  it('works with Tab, Enter and Space', async () => {
    render(<FaqAccordion items={ITEMS} />);
    await userEvent.tab();
    await userEvent.tab();
    expect(question('Second?')).toHaveFocus();
    await userEvent.keyboard('{Enter}');
    expect(question('Second?')).toHaveAttribute('aria-expanded', 'true');
    await userEvent.keyboard(' ');
    expect(question('Second?')).toHaveAttribute('aria-expanded', 'false');
  });

  it('names its answer, stands in a heading, and hides the sign from the screen reader', () => {
    render(<FaqAccordion items={ITEMS} />);
    ITEMS.forEach(({ question: name, answer }, index) => {
      const button = question(name);
      expect(button.closest('h3')).not.toBeNull();
      const target = document.getElementById(button.getAttribute('aria-controls') ?? '');
      expect(target).toHaveTextContent(answer);
      const sign = button.querySelector('[aria-hidden="true"]');
      expect(sign).toHaveTextContent(index === 0 ? '−' : '+');
    });
  });
});
