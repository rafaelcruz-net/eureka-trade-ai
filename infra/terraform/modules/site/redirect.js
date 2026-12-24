// CloudFront function (runtime cloudfront-js-2.0) of the commercial site, 261221-site-comercial U5 (SD-2). It runs before
// the cache: any host other than the root domain, such as www or the cloudfront.net address, goes to the root domain with
// the same path and query. The destination is always the fixed domain, never a value of the request.
// Terraform replaces __SITE_DOMAIN__; scripts/site/redirect.test.mjs tests this same file.
var SITE_DOMAIN = '__SITE_DOMAIN__';

// Keeps what a browser sends, escapes included, and encodes anything else, so no value breaks out of the header.
function safe(text) {
  return text.replace(/[^A-Za-z0-9\-._~!$'()*+,;:@\/?%=]+/g, encodeURIComponent);
}

function queryOf(querystring) {
  var parts = [];
  Object.keys(querystring).forEach(function (name) {
    var entry = querystring[name];
    (entry.multiValue || [entry]).forEach(function (item) {
      parts.push(item.value === '' ? safe(name) : safe(name) + '=' + safe(item.value));
    });
  });
  return parts.length === 0 ? '' : '?' + parts.join('&');
}

// CloudFront calls it by name.
function handler(event) {
  var request = event.request;
  var host = request.headers.host ? request.headers.host.value.toLowerCase() : '';
  if (host === SITE_DOMAIN) {
    return request;
  }
  return {
    statusCode: 301,
    statusDescription: 'Moved Permanently',
    headers: {
      location: { value: 'https://' + SITE_DOMAIN + safe(request.uri) + queryOf(request.querystring) },
      'strict-transport-security': { value: 'max-age=31536000' },
      'x-content-type-options': { value: 'nosniff' },
    },
  };
}
