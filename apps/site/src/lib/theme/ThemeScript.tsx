/**
 * 261221-site-comercial U1 (BR4.1 to BR4.3, BR5.3): the theme script of the <head>, with the SAME text as the one of
 * apps/web (src/lib/theme/ThemeScript.tsx there). It runs before the first paint and puts the class `dark` on <html>
 * only when the stored choice is exactly `dark`; any failure (blocked storage) leaves the light theme, with no error.
 *
 * The site has no server that makes a nonce, so the CSP authorizes this text by its SHA-256, computed by the build from
 * the generated page (scripts/csp.ts). The text is FIXED: no value ever enters it, it has no `src` and fetches nothing.
 *
 * This is the single file of the site that uses dangerouslySetInnerHTML (the named exception of react/no-danger in
 * eslint.config.mjs); theme-script-guard.test.ts checks that and compares the text with the one of the app.
 */
export const THEME_SCRIPT =
  "(function(){try{if(localStorage.getItem('memetrade.theme')==='dark'){document.documentElement.classList.add('dark');}}catch(_){}})();";

export function ThemeScript() {
  return <script dangerouslySetInnerHTML={{ __html: THEME_SCRIPT }} />;
}
