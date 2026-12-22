import { followPreviewRegion } from '@/features/preview/scroll-region';

/** 261221-site-comercial U4 (F4; US1.3, US1.4): jsdom measures nothing, so the widths and the observer are doubles. */
let notify: () => void = () => undefined;
const observed: Element[] = [];

class FakeObserver {
  constructor(callback: () => void) {
    notify = callback;
  }
  observe(element: Element) {
    observed.push(element);
  }
}

function region(content: number, visible: number) {
  const element = document.createElement('div');
  element.tabIndex = 0;
  element.append(document.createElement('div'));
  const size = { content, visible };
  Object.defineProperty(element, 'scrollWidth', { get: () => size.content });
  Object.defineProperty(element, 'clientWidth', { get: () => size.visible });
  return { element, size };
}

describe('followPreviewRegion', () => {
  beforeEach(() => {
    observed.length = 0;
    Object.defineProperty(globalThis, 'ResizeObserver', {
      value: FakeObserver,
      configurable: true,
    });
  });
  afterEach(() => {
    Reflect.deleteProperty(globalThis, 'ResizeObserver');
  });

  it('takes the focus away while the table fits', () => {
    const { element } = region(440, 440);
    followPreviewRegion(element);
    notify();
    expect(element).not.toHaveAttribute('tabindex');
  });

  it('keeps the focus while the table does not fit', () => {
    const { element } = region(440, 242);
    followPreviewRegion(element);
    notify();
    expect(element).toHaveAttribute('tabindex', '0');
  });

  it('follows the window in both directions', () => {
    const { element, size } = region(440, 492);
    followPreviewRegion(element);
    notify();
    size.visible = 282;
    notify();
    expect(element).toHaveAttribute('tabindex', '0');
    size.visible = 674;
    notify();
    expect(element).not.toHaveAttribute('tabindex');
  });

  it('watches the region and the table inside it, which grows with the text', () => {
    const { element } = region(440, 440);
    followPreviewRegion(element);
    expect(observed).toEqual([element, element.firstElementChild]);
  });

  it('leaves the focus on in a browser that cannot measure', () => {
    Reflect.deleteProperty(globalThis, 'ResizeObserver');
    const { element } = region(440, 440);
    followPreviewRegion(element);
    expect(element).toHaveAttribute('tabindex', '0');
  });
});
