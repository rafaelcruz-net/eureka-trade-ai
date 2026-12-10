import { render, screen, within } from '@testing-library/react';
import {
  Card,
  CardContent,
  CardDescription,
  CardFooter,
  CardHeader,
  CardTitle,
} from '@/components/ui/card';
import { Separator } from '@/components/ui/separator';
import { Skeleton } from '@/components/ui/skeleton';
import {
  Table,
  TableBody,
  TableCaption,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';

/**
 * 261206-frontend-redesign U1 (C2; BR1.7, BR1.18, BR1.23; AC5.1.5): Card, Table, Skeleton and Separator of the UI kit.
 */
describe('Card', () => {
  it('renders its parts in order, as plain containers', () => {
    render(
      <Card data-testid="card">
        <CardHeader>
          <CardTitle>Bots PAPER</CardTitle>
          <CardDescription>Seus bots</CardDescription>
        </CardHeader>
        <CardContent>conteúdo</CardContent>
        <CardFooter>rodapé</CardFooter>
      </Card>,
    );

    expect(screen.getByTestId('card')).toHaveTextContent('Bots PAPERSeus botsconteúdorodapé');
  });

  it('never grows past its column and wraps a long value inside (BR1.23)', () => {
    render(<Card data-testid="card" />);

    expect(screen.getByTestId('card')).toHaveClass(
      'min-w-0',
      '[overflow-wrap:anywhere]',
      'bg-card',
    );
  });

  // 261210-restyle-v2 U1 (BR5.3; US1.5): the card of the canvas, radius of 20 px (rounded-lg), border and no shadow.
  it('has the radius, the border and no shadow of the card of the canvas', () => {
    render(<Card data-testid="card" />);

    expect(screen.getByTestId('card')).toHaveClass(
      'rounded-lg',
      'border',
      'border-border',
      'shadow-none',
    );
  });

  it('separates the rows of a table with the inner divider of the theme', () => {
    render(
      <Table>
        <TableBody>
          <TableRow data-testid="row">
            <TableCell>PEPE</TableCell>
          </TableRow>
        </TableBody>
      </Table>,
    );

    expect(screen.getByTestId('row')).toHaveClass('border-b', 'border-divider');
  });

  it('accepts the element and role a screen needs through its props', () => {
    render(<Card role="region" aria-label="Painel" className="gap-2" />);

    expect(screen.getByRole('region', { name: 'Painel' })).toHaveClass('gap-2');
    expect(screen.getByRole('region', { name: 'Painel' })).not.toHaveClass('gap-4');
  });
});

describe('Table', () => {
  function Sample() {
    return (
      <Table data-testid="t">
        <TableCaption>Lista de tokens</TableCaption>
        <TableHeader>
          <TableRow>
            <TableHead scope="col" title="Endereço do token">
              Token
            </TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          <TableRow aria-selected="true">
            <TableCell>PEPE</TableCell>
          </TableRow>
        </TableBody>
      </Table>
    );
  }

  it('keeps the native markup the specs read (tbody tr td, th with title)', () => {
    render(<Sample />);

    const table = screen.getByRole('table', { name: 'Lista de tokens' });
    expect(table.querySelector('tbody tr td')).toHaveTextContent('PEPE');
    expect(within(table).getByRole('columnheader', { name: 'Token' })).toHaveAttribute(
      'title',
      'Endereço do token',
    );
  });

  it('uses tabular figures and marks the selected row', () => {
    render(<Sample />);

    expect(screen.getByTestId('t')).toHaveClass('tabular-nums');
    expect(screen.getByRole('row', { selected: true })).toHaveClass('aria-selected:bg-muted');
  });
});

describe('Skeleton', () => {
  it('is decorative: hidden from screen readers, with no role of its own', () => {
    render(<Skeleton data-testid="s" className="h-4 w-24" />);

    const skeleton = screen.getByTestId('s');
    expect(skeleton).toHaveAttribute('aria-hidden', 'true');
    expect(skeleton).not.toHaveAttribute('role');
    expect(skeleton).toHaveClass('animate-pulse', 'h-4', 'w-24');
  });
});

describe('Separator', () => {
  it('is decorative and horizontal by default', () => {
    render(<Separator data-testid="sep" />);

    expect(screen.getByTestId('sep')).toHaveAttribute('role', 'none');
    expect(screen.getByTestId('sep')).toHaveAttribute('data-orientation', 'horizontal');
  });

  it('becomes a separator for screen readers when it is not decorative', () => {
    render(<Separator decorative={false} orientation="vertical" />);

    expect(screen.getByRole('separator')).toHaveAttribute('aria-orientation', 'vertical');
  });
});
