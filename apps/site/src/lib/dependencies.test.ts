/**
 * @jest-environment node
 */
import { readFileSync } from 'node:fs';
import { join } from 'node:path';

/**
 * 261221-site-comercial U1 (BR6.2; team.md "Lista fechada de dependências"): the production packages of the site are a
 * closed list. A new one needs a recorded decision of the owner. Every version is exact.
 */
const PRODUCTION = ['clsx', 'lucide-react', 'react', 'react-dom', 'tailwind-merge'];

const manifest = JSON.parse(
  readFileSync(join(__dirname, '..', '..', 'package.json'), 'utf8'),
) as Record<'dependencies' | 'devDependencies', Record<string, string>>;

describe('the packages of the site', () => {
  it('has only the production packages of the closed list', () => {
    expect(Object.keys(manifest.dependencies).sort()).toEqual(PRODUCTION);
  });

  it('fixes every version', () => {
    for (const version of Object.values({
      ...manifest.dependencies,
      ...manifest.devDependencies,
    })) {
      expect(version).toMatch(/^\d+\.\d+\.\d+$/);
    }
  });
});
