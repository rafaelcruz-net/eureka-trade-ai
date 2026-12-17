import { render } from '@testing-library/react';
import { TokenAvatar, tokenInitials } from '@/components/ui/canvas/token-avatar';

/** 261216-web-canvas-fidelity U2 (BR2.12; boards Main and Scanner): the avatar of a token, only in apps/web. */
describe('TokenAvatar', () => {
  it('writes the first two letters of the symbol in capitals', () => {
    expect(tokenInitials('TOKEN A')).toBe('TO');
    expect(tokenInitials('bonk')).toBe('BO');
    expect(tokenInitials('$W1F')).toBe('W1');
  });

  it('is decorative: hidden from assistive technology, the symbol is written beside it', () => {
    const { container } = render(<TokenAvatar symbol="BONK" />);

    const avatar = container.querySelector('[data-slot="token-avatar"]');
    expect(avatar).toHaveAttribute('aria-hidden', 'true');
    expect(avatar).toHaveTextContent('BO');
  });

  it('is a circle in the colors of the PAPER pair of the theme, in bold', () => {
    const { container } = render(<TokenAvatar symbol="BONK" />);

    expect(container.firstChild).toHaveClass(
      'rounded-full',
      'bg-badge-paper-bg',
      'text-badge-paper-fg',
      'font-bold',
    );
  });

  it.each([
    ['sm', 'size-8', 'text-xs'],
    ['md', 'size-9', 'text-xs'],
    ['lg', 'size-10', 'text-support'],
  ] as const)('the size %s is %s with %s', (size, box, font) => {
    const { container } = render(<TokenAvatar symbol="WIF" size={size} />);

    expect(container.firstChild).toHaveClass(box, font);
  });

  it('is 32 px by default and has no style attribute', () => {
    const { container } = render(<TokenAvatar symbol="WIF" className="mt-1" />);

    expect(container.firstChild).toHaveClass('size-8', 'mt-1');
    expect((container.firstChild as HTMLElement).outerHTML).not.toContain('style=');
  });
});
