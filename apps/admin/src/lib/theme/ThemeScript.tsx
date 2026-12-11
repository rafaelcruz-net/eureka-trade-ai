/**
 * 261210-restyle-v2 U1 (contract C2; BR3.1 to BR3.5; NFR3.1 to NFR3.3, NFR4.1, NFR11.2): the theme script of the <head>.
 * It runs before the first paint and puts the class `dark` on <html> only when the stored choice is exactly `dark`, so a
 * page loaded with the dark theme never flashes light. Any failure (blocked storage) leaves the light theme, with no
 * error on the screen.
 *
 * Under the strict CSP of the app (script-src with the nonce of the request, no 'unsafe-inline') the script carries the
 * nonce the middleware hands over in `x-nonce`; without a nonce it is not rendered at all and the page stays light. Its
 * text is FIXED: no value of the request or of the storage is ever put into it; the stored value is only compared with
 * 'dark'. It has no `src`, no import and no fetch, and it is smaller than 1 KB.
 *
 * This is the single file of the app that uses dangerouslySetInnerHTML (the named exception of react/no-danger in
 * eslint.config.mjs); theme-script-guard.test.ts checks that and keeps the approved text. Changing the text means
 * changing that test, which shows in the diff.
 */
export const THEME_SCRIPT =
  "(function(){try{if(localStorage.getItem('memetrade.theme')==='dark'){document.documentElement.classList.add('dark');}}catch(_){}})();";

export function ThemeScript({ nonce }: { nonce?: string | null }) {
  if (!nonce) {
    return null;
  }
  return <script nonce={nonce} dangerouslySetInnerHTML={{ __html: THEME_SCRIPT }} />;
}
