import { render, screen, within } from '@testing-library/react';
import { SimpleHeader } from '@/components/ui/canvas/simple-header';

/** 261216-web-canvas-fidelity U3, Step 11 (BR3.17, BR3.19; boards WebConvite and WebTermos): the header without a session. */
function renderHeader(withEntry: boolean) {
  return render(
    <SimpleHeader
      testId="header"
      brand={<span>MemeTrade</span>}
      actions={
        <>
          <button type="button">Tema escuro</button>
          {withEntry ? <a href="/entrar">Entrar</a> : null}
        </>
      }
    />,
  );
}

describe('SimpleHeader', () => {
  it('is the banner of the page with the brand', () => {
    renderHeader(false);

    const header = screen.getByRole('banner');
    expect(header).toBe(screen.getByTestId('header'));
    expect(within(header).getByText('MemeTrade')).toBeInTheDocument();
  });

  it('puts the actions at the end: "Tema escuro" and, when asked, "Entrar"', () => {
    renderHeader(true);

    expect(screen.getByRole('button', { name: 'Tema escuro' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Entrar' })).toHaveAttribute('href', '/entrar');
  });

  it('has no "Entrar" when the screen does not ask for it', () => {
    renderHeader(false);

    expect(screen.queryByRole('link', { name: 'Entrar' })).toBeNull();
  });

  it('is drawn on the surface with the border of the line below', () => {
    renderHeader(false);

    expect(screen.getByTestId('header')).toHaveClass(
      'border-b',
      'border-border',
      'bg-card',
      'justify-between',
    );
  });

  it('renders no style attribute', () => {
    const { container } = renderHeader(true);

    expect(container.querySelector('[style]')).toBeNull();
  });
});
