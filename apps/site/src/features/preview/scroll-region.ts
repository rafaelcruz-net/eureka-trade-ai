/**
 * 261221-site-comercial U4 (F4; US1.3, US1.4): the region of the table of the preview takes the focus only while the
 * table does not fit, so the keyboard reaches what is out of sight and never stops at a region that does not scroll.
 *
 * The page leaves the build with the focus on. In a browser that cannot measure the region it stays on.
 */
export function followPreviewRegion(region: HTMLElement): void {
  if (typeof ResizeObserver === 'undefined') {
    return;
  }
  const update = () => {
    if (region.scrollWidth > region.clientWidth) {
      region.tabIndex = 0;
    } else {
      region.removeAttribute('tabindex');
    }
  };
  // The browser calls it once at the start and again when the region, or the table inside it, changes size.
  const observer = new ResizeObserver(update);
  observer.observe(region);
  for (const child of region.children) {
    observer.observe(child);
  }
}
