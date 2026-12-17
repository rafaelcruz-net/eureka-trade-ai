import { render, screen, within } from '@testing-library/react';
import { CONFIGURED, CURRENT } from '@/features/legal/fixtures';
import { LegalDocument } from '@/features/legal/LegalDocument';
import { RetentionTable } from '@/features/legal/RetentionTable';

/**
 * 261206-frontend-redesign U2 (W13, W14; BR2.10, BR2.13, BR2.17; AC2.3.2): the reading page of /termos and
 * /privacidade. jsdom has no layout, so these tests check the structure and the classes the browser applies: a column
 * of about 70 characters, the contents as the side column from 1280 px (sticky) and collapsed below 768 px, the DOM
 * order of today (contents before the sections), the retention table stacked below 768 px inside its TableScroll.
 */
describe('the reading page of the legal documents', () => {
  // 261216-web-canvas-fidelity U3 (BR3.19; Q11; WebTermos): the article of 760 px beside the index of 220 px.
  it('keeps the text in the article of 760 px beside the index of 220 px', () => {
    render(<LegalDocument document={CURRENT} kind="terms" isCurrent />);

    const article = screen.getByTestId('legal-document');
    // 261213-canvas-fidelity U3 (BR8.2): from 1280 px the contents are the first column and the text the second.
    expect(article).toHaveClass(
      'max-w-[760px]',
      'xl:grid-cols-[220px_minmax(0,760px)]',
      'xl:[&>:not(nav)]:col-start-2',
    );
    expect(screen.getByTestId('legal-title')).toHaveClass('text-[2.25rem]', 'font-bold');
    // The risk notice comes right after the summary, each section in a box of the canvas.
    const summary = screen.queryByTestId('legal-summary');
    const risk = screen.getByTestId('legal-risk-notice');
    if (summary) {
      expect(summary.compareDocumentPosition(risk) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    }
    expect(risk).toHaveAttribute('class', expect.stringContaining('rounded-lg'));
  });

  it('from 1280 px the contents are the side column that stays in view while the text scrolls', () => {
    render(<LegalDocument document={CURRENT} kind="terms" isCurrent />);

    const toc = screen.getByRole('navigation', { name: 'Nesta página' });
    // 261213-canvas-fidelity U3 (BR8.2): the side column is the left one, as in the canvas.
    expect(toc).toHaveClass('xl:sticky', 'xl:col-start-1', 'xl:self-start');
  });

  it('keeps the contents before the sections in the DOM (the order of the keyboard does not change)', () => {
    render(<LegalDocument document={CURRENT} kind="terms" isCurrent />);

    const toc = screen.getByTestId('legal-toc');
    const firstSection = screen.getAllByTestId('legal-section')[0] as HTMLElement;
    expect(
      toc.compareDocumentPosition(firstSection) & Node.DOCUMENT_POSITION_FOLLOWING,
    ).toBeTruthy();
  });

  it('below 768 px the list of the contents hides while the toggle is closed', () => {
    render(<LegalDocument document={CURRENT} kind="terms" isCurrent />);

    const toc = screen.getByTestId('legal-toc');
    expect(toc).toHaveAttribute('data-open', 'false');
    expect(within(toc).getByRole('list')).toHaveClass('max-md:group-data-[open=false]:hidden');
    expect(screen.getByTestId('legal-toc-toggle')).toHaveClass('md:hidden');
  });

  it('the heading of a section shows a focus outline when the contents move the focus to it', () => {
    render(<LegalDocument document={CURRENT} kind="terms" isCurrent />);

    const heading = screen.getByRole('heading', { level: 2, name: 'Contas' });
    expect(heading).toHaveClass('focus:outline-2', 'focus:outline-ring');
    expect(heading.className).not.toMatch(/outline-none/);
  });

  it('the retention table sits in its own TableScroll and stacks its rows with labels below 768 px', () => {
    render(<RetentionTable items={CONFIGURED.retention} />);

    const scroll = screen.getByTestId('legal-retention-scroll');
    expect(scroll).toHaveAttribute('role', 'region');
    const table = within(scroll).getByTestId('legal-retention-table');
    expect(table.className).toContain('max-md:[&_tbody_tr]:block');
    expect(table.className).toContain('max-md:[&_thead]:sr-only');
    const firstCell = within(table).getAllByRole('cell')[0] as HTMLElement;
    expect(firstCell).toHaveAttribute('data-label');
  });

  it('an empty retention says so in text, without a table', () => {
    render(<RetentionTable items={[]} />);

    expect(screen.getByTestId('legal-retention-empty')).toBeInTheDocument();
    expect(screen.queryByRole('table')).toBeNull();
  });

  // 261213-canvas-fidelity U3 (BR8.1, BR8.2; WebTermos): the h1 is still the first content of the article and every
  // other child takes the text column, so moving the contents to the left never changes the order of the keyboard.
  it('keeps the h1 as the first heading of the article and every child but the contents in the text column', () => {
    render(<LegalDocument document={CURRENT} kind="terms" isCurrent />);

    const article = screen.getByTestId('legal-document');
    const headings = within(article).getAllByRole('heading');
    expect(headings[0]?.tagName).toBe('H1');
    expect(article.className).toContain('xl:[&>:not(nav)]:col-start-2');
    expect(article.querySelector('[style]')).toBeNull();
  });
});
