import { renderToString } from 'react-dom/server';
import { Page, type PageProps } from '@/Page';

/** The entry of the build that generates the page (scripts/build.ts); it never runs in the browser. */
export function renderPage(props: PageProps): string {
  return `<!doctype html>${renderToString(<Page {...props} />)}\n`;
}
