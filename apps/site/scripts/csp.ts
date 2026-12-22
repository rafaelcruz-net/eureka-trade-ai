import { createHash } from 'node:crypto';
import { posix } from 'node:path';
import { CSP_FILE, type OutputFile } from './output.ts';

/**
 * 261221-site-comercial U1 (BR5.1 to BR5.3, SD-8; contract C8): the CSP of the site, computed by the build from the
 * generated pages, and the guard that checks the output against it. Whoever serves the page (the local server, the
 * CloudFront of the U5) reads csp.json; nobody copies the policy by hand.
 */
export interface SiteCsp {
  policy: string;
  scriptHashes: string[];
  apiOrigin: string;
  buildSha: string;
}

/**
 * The approved text of the theme script, the only inline script of the site. Changing the script means changing this
 * line too, which shows in the diff (csp.test.ts compares it with src/lib/theme/ThemeScript.tsx).
 */
export const APPROVED_INLINE_SCRIPT =
  "(function(){try{if(localStorage.getItem('memetrade.theme')==='dark'){document.documentElement.classList.add('dark');}}catch(_){}})();";

const ATTRIBUTES = `(?:"[^"]*"|'[^']*'|[^'">])*`;
const SCRIPT = new RegExp(`<script\\b(${ATTRIBUTES})>([\\s\\S]*?)</script\\s*>`, 'gi');
const TAG = new RegExp(`<([a-z][a-z0-9-]*)\\b(${ATTRIBUTES})>`, 'gi');
const ATTRIBUTE = /([^\s"'<>/=]+)(?:\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'<>]+)))?/g;
/** The attributes that load something; a link of navigation (<a href>) loads nothing. */
const LOADERS = ['src', 'srcset', 'poster', 'data', 'xlink:href'];
/** The kinds of <link> that only describe the page. */
const DESCRIPTIVE_LINKS = ['canonical', 'alternate'];

export function scriptHash(text: string): string {
  return `sha256-${createHash('sha256').update(text, 'utf8').digest('base64')}`;
}

/** The policy of the contract C8. */
export function buildPolicy(scriptHashes: string[], apiOrigin: string): string {
  return [
    `default-src 'self'`,
    [`script-src 'self'`, ...scriptHashes.map((hash) => `'${hash}'`)].join(' '),
    `style-src 'self'`,
    `font-src 'self'`,
    `img-src 'self'`,
    `connect-src 'self' ${apiOrigin}`,
    `form-action 'none'`,
    `frame-ancestors 'none'`,
    `base-uri 'none'`,
    `object-src 'none'`,
  ].join('; ');
}

function attributes(text: string): Map<string, string> {
  return new Map(
    [...text.matchAll(ATTRIBUTE)].map((match) => [
      (match[1] as string).toLowerCase(),
      match[2] ?? match[3] ?? match[4] ?? '',
    ]),
  );
}

/** The texts of the inline scripts of a page. */
export function inlineScripts(html: string): string[] {
  return [...html.matchAll(SCRIPT)]
    .filter((match) => !attributes(match[1] as string).has('src'))
    .map((match) => match[2] as string);
}

const isHtml = (file: OutputFile) => file.path.endsWith('.html');
const isCss = (file: OutputFile) => file.path.endsWith('.css');

/** The content of csp.json for the generated pages (BR5.1). */
export function computeCsp(files: OutputFile[], apiOrigin: string, buildSha: string): SiteCsp {
  const texts = files.filter(isHtml).flatMap((file) => inlineScripts(file.body.toString('utf8')));
  const scriptHashes = [...new Set(texts.map(scriptHash))];
  return { policy: buildPolicy(scriptHashes, apiOrigin), scriptHashes, apiOrigin, buildSha };
}

/** The address of a file of the own site, from the page or stylesheet that names it, or null when it is another. */
function ownFile(address: string, from: string): string | null {
  if (/^[a-z][a-z0-9+.-]*:/i.test(address) || address.startsWith('//')) {
    return null;
  }
  const path = (address.split(/[?#]/)[0] as string).replaceAll('\\', '/');
  return path.startsWith('/')
    ? posix.normalize(path).slice(1)
    : posix.normalize(posix.join(posix.dirname(from), path));
}

/** Every problem of the output against the policy (BR5.2, BR5.3), each with its file and its reason. */
export function findProblems(files: OutputFile[], csp: SiteCsp): string[] {
  const problems: string[] = [];
  const paths = new Set(files.map((file) => file.path));
  const seen = new Set<string>();

  const checkResource = (file: string, address: string, what: string) => {
    const target = ownFile(address.trim(), file);
    if (target === null) {
      problems.push(`${file}: ${what} from another origin (${address})`);
    } else if (!paths.has(target)) {
      problems.push(`${file}: ${what} that is not in the output (${address})`);
    }
  };

  for (const file of files.filter(isHtml)) {
    const html = file.body.toString('utf8');
    for (const text of inlineScripts(html)) {
      const hash = scriptHash(text);
      seen.add(hash);
      if (!csp.scriptHashes.includes(hash)) {
        problems.push(`${file.path}: inline script without its hash in the policy (${hash})`);
      }
      if (text !== APPROVED_INLINE_SCRIPT) {
        problems.push(`${file.path}: inline script with a text that was not approved (${hash})`);
      }
    }
    // The bodies of the scripts are out: a "<" in a script is not a tag.
    for (const match of html.replace(SCRIPT, '<script$1></script>').matchAll(TAG)) {
      const tag = (match[1] as string).toLowerCase();
      const values = attributes(match[2] as string);
      if (tag === 'style') {
        problems.push(`${file.path}: <style> block`);
      }
      if (tag === 'base') {
        problems.push(`${file.path}: <base> changes every address of the page`);
      }
      for (const [name, value] of values) {
        if (name === 'style') {
          problems.push(`${file.path}: style attribute in <${tag}>`);
        } else if (/^on[a-z]+$/.test(name)) {
          problems.push(`${file.path}: inline handler ${name} in <${tag}>`);
        } else if (LOADERS.includes(name)) {
          const addresses =
            name === 'srcset'
              ? value.split(',').map((part) => part.trim().split(/\s+/)[0] as string)
              : [value];
          addresses.forEach((address) => checkResource(file.path, address, `<${tag}> resource`));
        }
      }
      const kinds = (values.get('rel') ?? '').toLowerCase().split(/\s+/);
      if (tag === 'link' && !kinds.some((kind) => DESCRIPTIVE_LINKS.includes(kind))) {
        checkResource(file.path, values.get('href') ?? '', `<link rel="${kinds.join(' ')}">`);
      }
    }
  }

  for (const file of files.filter(isCss)) {
    const css = file.body.toString('utf8').replace(/\/\*[\s\S]*?\*\//g, '');
    for (const match of css.matchAll(/url\(\s*(?:"([^"]*)"|'([^']*)'|([^)\s]*))\s*\)/gi)) {
      checkResource(file.path, (match[1] ?? match[2] ?? match[3]) as string, 'url()');
    }
    for (const match of css.matchAll(/@import\s+(?:"([^"]*)"|'([^']*)')/gi)) {
      checkResource(file.path, (match[1] ?? match[2]) as string, '@import');
    }
  }

  for (const hash of csp.scriptHashes.filter((item) => !seen.has(item))) {
    problems.push(`${CSP_FILE}: hash without a script in the output (${hash})`);
  }
  for (const directive of csp.policy.split(';').map((part) => part.trim())) {
    const [name, ...values] = directive.split(/\s+/);
    for (const value of values) {
      const allowed =
        value === `'self'` ||
        value === `'none'` ||
        (name === 'script-src' && csp.scriptHashes.some((hash) => value === `'${hash}'`)) ||
        (name === 'connect-src' && value === csp.apiOrigin);
      if (!allowed) {
        problems.push(`${CSP_FILE}: ${name} allows ${value}`);
      }
    }
  }
  if (csp.policy !== buildPolicy(csp.scriptHashes, csp.apiOrigin)) {
    problems.push(`${CSP_FILE}: the policy is not the one of the contract`);
  }
  return problems;
}

/** Stops the build with every problem named. */
export function checkOutput(files: OutputFile[], csp: SiteCsp): void {
  const problems = findProblems(files, csp);
  if (problems.length > 0) {
    throw new Error(`The output of the site breaks its CSP:\n- ${problems.join('\n- ')}`);
  }
}
