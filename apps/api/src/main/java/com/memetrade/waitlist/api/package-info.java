/**
 * Public package of the Waitlist module (261221-site-comercial): the requests for an invite made on the commercial site
 * and their totals per day. The public route {@code POST /api/v1/waitlist/requests} is the only way in; other modules
 * read and delete requests only through these interfaces, inside their own transaction.
 */
package com.memetrade.waitlist.api;
