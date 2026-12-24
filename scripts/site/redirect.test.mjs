// Test of the CloudFront function of the commercial site (261221-site-comercial U5, SD-2), over the same file Terraform
// sends, with the same replacement of the domain. Run with: node --test scripts/site/redirect.test.mjs
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { runInNewContext } from 'node:vm';

const file = readFileSync(new URL('../../infra/terraform/modules/site/redirect.js', import.meta.url), 'utf8');
// A bare context: the function may use only what the language itself has, as in CloudFront.
const handler = runInNewContext(`${file.replaceAll('__SITE_DOMAIN__', 'example.com')}\nhandler;`, {});

function event(host, uri = '/', querystring = {}) {
  return { request: { method: 'GET', uri, querystring, headers: host === null ? {} : { host: { value: host } } } };
}
const locationOf = (...args) => handler(event(...args)).headers.location.value;

test('the root domain goes on to the cache, unchanged and in any case of letters', () => {
  for (const host of ['example.com', 'Example.COM']) {
    const sent = event(host, '/assets/client.js', { a: { value: '1' } });
    const copy = structuredClone(sent);
    assert.equal(handler(sent), sent.request);
    assert.deepEqual(sent, copy);
  }
});

test('www goes to the root domain with the same path and query', () => {
  const answer = handler(event('www.example.com', '/a/b.html', { utm: { value: 'x%20y' }, flag: { value: '' } }));
  assert.equal(answer.statusCode, 301);
  assert.equal(answer.headers.location.value, 'https://example.com/a/b.html?utm=x%20y&flag');
});

test('any other host goes to the root domain, never to a value of the request', () => {
  for (const host of ['d111111abcdef8.cloudfront.net', 'example.com.evil.example.net', 'evil.example.net', null]) {
    assert.equal(locationOf(host, '/'), 'https://example.com/');
  }
  assert.equal(new URL(locationOf('www.example.com', '//evil.example.net/x')).host, 'example.com');
  assert.equal(new URL(locationOf('www.example.com', '/@evil.example.net')).host, 'example.com');
});

test('a repeated parameter keeps every value', () => {
  const query = { a: { value: '1', multiValue: [{ value: '1' }, { value: '2=3' }] } };
  assert.equal(locationOf('www.example.com', '/', query), 'https://example.com/?a=1&a=2=3');
});

test('no value breaks out of the header', () => {
  const location = locationOf('www.example.com', '/x\r\nset-cookie: a=1', { 'b\n': { value: 'é&c="<' } });
  assert.match(location, /^https:\/\/example\.com\/[\x21-\x7e]+$/);
  assert.doesNotMatch(location, /["<\s]/);
  assert.ok(location.endsWith('?b%0A=%C3%A9%26c=%22%3C'));
});

test('the redirect carries HSTS and nosniff, and no content', () => {
  const answer = handler(event('www.example.com'));
  assert.equal(answer.headers['strict-transport-security'].value, 'max-age=31536000');
  assert.equal(answer.headers['x-content-type-options'].value, 'nosniff');
  assert.equal(answer.body, undefined);
});
