import { render, screen } from '@testing-library/react';
import NotFound from '@/app/not-found';

/** 261216-web-canvas-fidelity U3, Step 20 (BR3.17; FR8.3; US3.7; WebConvite): the page of a route that does not exist. */
describe('the page not found', () => {
  it('has one h1 "Página não encontrada" in the central card', () => {
    render(<NotFound />);

    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Página não encontrada');
    expect(screen.getByTestId('not-found')).toHaveAttribute('data-slot', 'canvas-card');
  });

  it('leads to the entry with a link drawn as a button, never underlined', () => {
    render(<NotFound />);

    const link = screen.getByRole('link', { name: 'Ir para a entrada' });
    expect(link).toHaveAttribute('href', '/entrar');
    expect(link).toHaveClass('no-underline');
  });

  it('has the simple header with the brand and "Tema escuro"', () => {
    render(<NotFound />);

    expect(screen.getByRole('banner')).toHaveAttribute('data-slot', 'simple-header');
    expect(screen.getByRole('button', { name: 'Tema escuro' })).toBeInTheDocument();
    expect(screen.getByRole('banner')).toHaveTextContent('MemeTrade');
  });

  it('says what happened without any data', () => {
    render(<NotFound />);

    expect(screen.getByRole('main')).toHaveTextContent(
      'O endereço que você abriu não existe ou mudou.',
    );
  });

  it('renders no style attribute', () => {
    const { container } = render(<NotFound />);

    expect(container.querySelector('[style]')).toBeNull();
  });
});
