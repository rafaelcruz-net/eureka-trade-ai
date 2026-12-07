import {
  denseTableClasses,
  formClasses,
  noticeClasses,
  textLinkClasses,
  textareaClasses,
  unknownValueClasses,
} from '@/components/screen-classes';

/**
 * 261206-frontend-redesign U4 (BR4.10, BR4.12, BR4.19; NFR6.3): the classes the admin screens share in place of the old
 * globals.css. Only colors of the theme; a notice never relies on color alone (its text says the same).
 */
describe('the shared classes of the admin screens', () => {
  it.each([
    ['default', 'border-l-primary'],
    ['destructive', 'border-l-destructive'],
    ['warning', 'border-l-warning'],
    ['real', 'border-l-real'],
  ] as const)('a %s notice has the colored side of its tone', (tone, side) => {
    expect(noticeClasses(tone)).toContain(side);
    expect(noticeClasses(tone)).toContain('bg-card');
  });

  it('a notice takes the extra classes of the screen, the last one of a group winning', () => {
    expect(noticeClasses('default', 'max-w-[70ch] my-2')).toContain('max-w-[70ch]');
    expect(noticeClasses('default', 'my-2')).not.toMatch(/(^|\s)my-0(\s|$)/);
  });

  it('a dense table keeps its header fixed at the top of its scroll region (BR4.10)', () => {
    expect(denseTableClasses).toContain('[&_thead]:sticky');
    expect(denseTableClasses).toContain('[&_thead]:top-0');
    expect(denseTableClasses).toContain('[&_thead]:bg-card');
  });

  it('a form is one column that never widens the page at 360 px (NFR6.3)', () => {
    expect(formClasses).toContain('grid-cols-[minmax(0,1fr)]');
    expect(formClasses).toContain('min-w-0');
  });

  it('links and text fields show the focus ring of the theme (BR4.19)', () => {
    for (const classes of [textLinkClasses, textareaClasses]) {
      expect(classes).toContain('focus-visible:ring-2');
      expect(classes).toContain('focus-visible:ring-ring');
    }
  });

  it('an unknown value has its own color and style, never zero', () => {
    expect(unknownValueClasses).toBe('text-unknown italic');
  });
});
