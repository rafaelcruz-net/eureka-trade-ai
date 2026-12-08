import { render, screen } from '@testing-library/react';
import { TableScroll } from '@/components/TableScroll';

describe('TableScroll', () => {
  it('is a named, focusable region around the table', () => {
    render(
      <TableScroll label="Meus pedidos" testId="scroll">
        <table />
      </TableScroll>,
    );

    const region = screen.getByRole('region', { name: 'Meus pedidos' });
    expect(region).toHaveAttribute('tabindex', '0');
    expect(region).toHaveAttribute('data-testid', 'scroll');
  });

  // Regression of the red ci 293ea3b (smoke, zz-u2-screen-width): an `sr-only` header text is absolute, and without a
  // positioned region it escaped the horizontal scroll and widened /conta by 141 px at 360 px.
  it('scrolls sideways inside itself and contains absolute content', () => {
    render(
      <TableScroll label="Meus pedidos" testId="scroll">
        <table />
      </TableScroll>,
    );

    expect(screen.getByTestId('scroll')).toHaveClass('relative', 'max-w-full', 'overflow-x-auto');
  });

  // 261206-frontend-redesign U3 (BR3.7, BR3.10): the region is marked by data-slot instead of the old class name, and a
  // screen adds its own classes (the orders of the REAL hide it below 768 px).
  it('is marked by data-slot, without the old class name, and takes the classes of the screen', () => {
    render(
      <TableScroll label="Ordens" testId="scroll" className="hidden md:block">
        <table />
      </TableScroll>,
    );

    const region = screen.getByTestId('scroll');
    expect(region).toHaveAttribute('data-slot', 'table-scroll');
    expect(region).not.toHaveClass('table-scroll');
    expect(region).toHaveClass('hidden', 'md:block', 'relative', 'overflow-x-auto');
  });
});
