import { render, screen } from '@testing-library/react';
import { TableScroll } from '@/components/TableScroll';

/** 261206-frontend-redesign U4 (BR4.10; NFR6.3): the scroll region of the admin lists, as in apps/web. */
describe('TableScroll', () => {
  it('is a named, focusable region around the table', () => {
    render(
      <TableScroll label="Convites" testId="scroll">
        <table />
      </TableScroll>,
    );

    const region = screen.getByRole('region', { name: 'Convites' });
    expect(region).toHaveAttribute('tabindex', '0');
    expect(region).toHaveAttribute('data-testid', 'scroll');
  });

  // The same fix as the red ci 293ea3b of the web (zz-u2-screen-width): an `sr-only` header text is absolute, and
  // without a positioned region it escaped the horizontal scroll and widened the page at 360 px.
  it('scrolls sideways inside itself and contains absolute content', () => {
    render(
      <TableScroll label="Convites" testId="scroll">
        <table />
      </TableScroll>,
    );

    expect(screen.getByTestId('scroll')).toHaveClass('relative', 'max-w-full', 'overflow-x-auto');
  });

  it('scrolls a long list inside itself, where the sticky header of the dense tables stays fixed (BR4.10)', () => {
    render(
      <TableScroll label="Convites" testId="scroll">
        <table />
      </TableScroll>,
    );

    expect(screen.getByTestId('scroll')).toHaveClass('max-h-[70dvh]', 'overflow-y-auto');
  });

  it('shows the focus ring of the theme on the region, never a bare outline-none', () => {
    render(
      <TableScroll label="Convites" testId="scroll">
        <table />
      </TableScroll>,
    );

    expect(screen.getByTestId('scroll')).toHaveClass(
      'focus-visible:ring-2',
      'focus-visible:ring-ring',
    );
  });
});
