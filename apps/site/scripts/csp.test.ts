/**
 * @jest-environment node
 */
import { THEME_SCRIPT } from '@/lib/theme/ThemeScript';
import {
  APPROVED_INLINE_SCRIPT,
  buildPolicy,
  checkOutput,
  computeCsp,
  findProblems,
  scriptHash,
  type SiteCsp,
} from './csp';
import type { OutputFile } from './output';

/**
 * 261221-site-comercial U1 (BR5.1 to BR5.3, SD-8; C8): the policy of the contract and the guard, with one planted
 * breach at a time; each one must stop the build and name the file and the reason.
 */
const API = 'https://api.example.com';
const file = (path: string, text: string): OutputFile => ({ path, body: Buffer.from(text) });

const HEAD = `<script>${APPROVED_INLINE_SCRIPT}</script><link rel="stylesheet" href="/assets/a.css"/>`;
const page = (extra = '', head = HEAD) =>
  `<!doctype html><html><head>${head}<script type="module" src="/assets/a.js"></script></head><body><a href="https://app.example.com/entrar">Entrar</a>${extra}</body></html>`;
const output = (html = page(), css = 'body{color:red}') => [
  file('index.html', html),
  file('assets/a.js', 'let a = "<style>"'),
  file('assets/a.css', css),
  file('assets/f.woff2', 'x'),
];
const clean = computeCsp(output(), API, 'abc');

describe('the policy', () => {
  it('is the one of the contract, with the hash of the theme script', () => {
    const hash = scriptHash(APPROVED_INLINE_SCRIPT);
    expect(clean).toEqual({
      policy: `default-src 'self'; script-src 'self' '${hash}'; style-src 'self'; font-src 'self'; img-src 'self'; connect-src 'self' ${API}; form-action 'none'; frame-ancestors 'none'; base-uri 'none'; object-src 'none'`,
      scriptHashes: [hash],
      apiOrigin: API,
      buildSha: 'abc',
    });
    expect(hash).toMatch(/^sha256-[A-Za-z0-9+/]+=*$/);
    // The hash any other tool gives for the known text "alert(1)".
    expect(scriptHash('alert(1)')).toBe('sha256-bhHHL3z2vDgxUt0W3dWQOrprscmda2Y5pLsLg4GF+pI=');
  });

  it('approves the text of the theme script of the site', () => {
    expect(APPROVED_INLINE_SCRIPT).toBe(THEME_SCRIPT);
  });

  it('accepts a clean output, links to the app included', () => {
    expect(findProblems(output(), clean)).toEqual([]);
    expect(() => checkOutput(output(), clean)).not.toThrow();
  });
});

describe('the guard, breach by breach', () => {
  const policyWith = (change: (policy: string) => string): SiteCsp => ({
    ...clean,
    policy: change(clean.policy),
  });

  it.each<[string, OutputFile[], SiteCsp, RegExp]>([
    [
      'an inline script without its hash',
      output(page('<script>alert(1)</script>')),
      clean,
      /index\.html: inline script without its hash/,
    ],
    [
      'a hash without a script',
      output(page('', '<link rel="stylesheet" href="/assets/a.css"/>')),
      clean,
      /csp\.json: hash without a script/,
    ],
    [
      'unsafe-inline',
      output(),
      policyWith((p) => p.replace("style-src 'self'", "style-src 'self' 'unsafe-inline'")),
      /csp\.json: style-src allows 'unsafe-inline'/,
    ],
    [
      'unsafe-eval',
      output(),
      policyWith((p) => p.replace("script-src 'self'", "script-src 'self' 'unsafe-eval'")),
      /csp\.json: script-src allows 'unsafe-eval'/,
    ],
    [
      'a whole scheme',
      output(),
      policyWith((p) => p.replace("img-src 'self'", 'img-src https:')),
      /csp\.json: img-src allows https:/,
    ],
    [
      'the origin of a third party',
      output(),
      policyWith((p) => p.replace("font-src 'self'", "font-src 'self' https://fonts.gstatic.com")),
      /csp\.json: font-src allows https:\/\/fonts\.gstatic\.com/,
    ],
    [
      'the origin of the api outside connect-src',
      output(),
      policyWith((p) => p.replace("img-src 'self'", `img-src 'self' ${API}`)),
      /csp\.json: img-src allows https:\/\/api/,
    ],
    [
      'a directive that is missing',
      output(),
      policyWith((p) => p.replace("; form-action 'none'", '')),
      /csp\.json: the policy is not the one of the contract/,
    ],
    [
      'a style attribute',
      output(page('<p style="color:red">x</p>')),
      clean,
      /index\.html: style attribute in <p>/,
    ],
    [
      'a <style> block',
      output(page('<style>p{color:red}</style>')),
      clean,
      /index\.html: <style> block/,
    ],
    [
      'an inline handler',
      output(page('<button onclick="a()">x</button>')),
      clean,
      /index\.html: inline handler onclick in <button>/,
    ],
    ['a <base>', output(page('<base href="/x/">')), clean, /index\.html: <base>/],
    [
      'a script of another origin',
      output(page('<script src="https://cdn.example.net/a.js"></script>')),
      clean,
      /index\.html: <script> resource from another origin/,
    ],
    [
      'an image of another origin, without the scheme',
      output(page('<img src="//cdn.example.net/a.png">')),
      clean,
      /index\.html: <img> resource from another origin/,
    ],
    [
      'an image of another origin in srcset',
      output(page('<img srcset="/assets/f.woff2 1x, https://cdn.example.net/b.png 2x">')),
      clean,
      /index\.html: <img> resource from another origin \(https:\/\/cdn/,
    ],
    [
      'a stylesheet of another origin',
      output(page('', `${HEAD}<link rel="stylesheet" href="https://fonts.googleapis.com/css2">`)),
      clean,
      /index\.html: <link rel="stylesheet"> from another origin/,
    ],
    [
      'a font of another origin',
      output(page(), '@font-face{src:url(https://fonts.gstatic.com/a.woff2)}'),
      clean,
      /assets\/a\.css: url\(\) from another origin/,
    ],
    [
      'a stylesheet that imports another',
      output(page(), '@import "https://cdn.example.net/a.css";'),
      clean,
      /assets\/a\.css: @import from another origin/,
    ],
    [
      'a file inside the address',
      output(page(), 'p{background:url("data:image/png;base64,AA==")}'),
      clean,
      /assets\/a\.css: url\(\) from another origin/,
    ],
    [
      'a file that does not exist',
      output(page('<img src="/assets/none.svg">')),
      clean,
      /index\.html: <img> resource that is not in the output/,
    ],
  ])('stops on %s', (_name, files, csp, reason) => {
    expect(() => checkOutput(files, csp)).toThrow(reason);
  });

  it('stops on another text of the theme script, even with its own hash in the policy', () => {
    const changed = page().replace("==='dark'", "!=='light'");
    const files = output(changed);
    expect(() => checkOutput(files, computeCsp(files, API, ''))).toThrow(
      /index\.html: inline script with a text that was not approved/,
    );
  });

  it('reads the pages of every folder and resolves the addresses from each stylesheet', () => {
    const files = [
      ...output(page(), 'p{background:url(./f.woff2)}'),
      file('sub/index.html', '<p style="x">y</p>'),
    ];
    expect(findProblems(files, clean)).toEqual(['sub/index.html: style attribute in <p>']);
  });

  it('builds a policy without a hash when no page has an inline script', () => {
    expect(buildPolicy([], API)).toContain("script-src 'self'; style-src");
  });
});
