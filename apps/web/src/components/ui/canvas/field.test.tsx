import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { CanvasField, CanvasInput, CanvasLabel } from '@/components/ui/canvas/field';
import { cn } from '@/lib/utils';

/**
 * 261216-web-canvas-fidelity U1 (BR1.4, BR1.5; US1.2; Estilo): the label and the field of the canvas, only in apps/web.
 */
describe('CanvasField', () => {
  it('links the label to its field, so the field has the visible label as its name', () => {
    render(<CanvasField id="bot-name" label="Nome do bot" />);

    const field = screen.getByRole('textbox', { name: 'Nome do bot' });
    expect(field).toHaveAttribute('id', 'bot-name');
    expect(field).not.toHaveAttribute('aria-invalid');
    expect(field).not.toHaveAttribute('aria-describedby');
  });

  it('draws the label at 13 px, 600, in the support color', () => {
    render(<CanvasField id="f" label="Rótulo" />);

    expect(screen.getByText('Rótulo')).toHaveClass(
      'text-support',
      'font-semibold',
      'text-text-secondary',
    );
  });

  it('draws the field at 44 px, radius 12, with the border of the canvas and 15 px of text', () => {
    render(<CanvasField id="f" label="Rótulo" />);

    expect(screen.getByRole('textbox')).toHaveClass(
      'h-11',
      'rounded-md',
      'border-btn-border',
      'bg-card',
      'px-3.5',
      'text-base',
      'focus-visible:ring-ring',
    );
  });

  it('links the help and the error by aria-describedby and marks the field invalid with an error', () => {
    render(<CanvasField id="cap" label="Teto" help="Em SOL" error="Informe um valor." />);

    const field = screen.getByRole('textbox', { name: 'Teto' });
    expect(field).toHaveAttribute('aria-describedby', 'cap-help cap-error');
    expect(field).toHaveAttribute('aria-invalid', 'true');
    expect(field).toHaveAccessibleDescription('Em SOL Informe um valor.');
    expect(screen.getByText('Informe um valor.')).toHaveClass('text-destructive');
  });

  it('passes the typing and the native attributes to the input', async () => {
    const onChange = jest.fn();
    render(<CanvasField id="f" label="Rótulo" onChange={onChange} placeholder="0,5" />);

    const field = screen.getByRole('textbox');
    expect(field).toHaveAttribute('placeholder', '0,5');
    await userEvent.type(field, 'ab');
    expect(onChange).toHaveBeenCalledTimes(2);
  });

  it('keeps the font size of the canvas when a screen merges classes (tailwind-merge knows the tokens)', () => {
    render(
      <>
        <CanvasLabel htmlFor="x" className="text-foreground">
          Outro
        </CanvasLabel>
        <CanvasInput id="x" className="max-w-form" />
      </>,
    );

    expect(screen.getByText('Outro')).toHaveClass('text-support', 'text-foreground');
    expect(screen.getByText('Outro')).not.toHaveClass('text-text-secondary');
    expect(screen.getByRole('textbox', { name: 'Outro' })).toHaveClass('max-w-form', 'w-full');
    expect(cn('rounded-md', 'rounded-inner')).toBe('rounded-inner');
    expect(cn('text-sm', 'text-section-label')).toBe('text-section-label');
  });

  it('never writes a style attribute', () => {
    const { container } = render(<CanvasField id="f" label="Rótulo" help="Ajuda" error="Erro" />);

    expect(container.querySelector('[style]')).toBeNull();
  });

  // 261216-web-canvas-fidelity U2: a screen keeps the data-testid of the error of today.
  it('gives the error the data-testid the screen passes', () => {
    render(<CanvasField id="f" label="Rótulo" error="Erro" errorTestId="f-error" />);

    expect(screen.getByTestId('f-error')).toHaveTextContent('Erro');
    expect(screen.getByTestId('f-error')).toHaveAttribute('id', 'f-error');
  });
});
