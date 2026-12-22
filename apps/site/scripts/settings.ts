/**
 * 261221-site-comercial U1 (BR4.8, SD-8): the values the build of the site needs. The origin of the api goes to the CSP
 * and to the form; the origin of the app, to the links "Entrar" and "Política de privacidade". Without one of them, or
 * with a value that is not exactly an origin, the build stops. The commit may be empty (a local build).
 */
export interface BuildSettings {
  apiOrigin: string;
  appOrigin: string;
  buildSha: string;
}

function origin(env: NodeJS.ProcessEnv, name: string): string {
  const value = env[name] ?? '';
  if (value === '') {
    throw new Error(`${name} is required: the build of the site has no default for it`);
  }
  const url = URL.canParse(value) ? new URL(value) : null;
  if (!url || !['http:', 'https:'].includes(url.protocol) || url.origin !== value) {
    throw new Error(
      `${name} must be an origin, such as https://app.example.com, with no path and no "/" at the end`,
    );
  }
  return value;
}

export function readSettings(env: NodeJS.ProcessEnv): BuildSettings {
  return {
    apiOrigin: origin(env, 'SITE_API_ORIGIN'),
    appOrigin: origin(env, 'SITE_APP_ORIGIN'),
    buildSha: env['BUILD_SHA'] ?? '',
  };
}
