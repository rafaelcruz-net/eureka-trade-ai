/**
 * Public package of the SiteVisits module (261221-site-comercial U6): how many times the page of the commercial site was
 * opened, per UTC day. The public route {@code POST /api/v1/site/visits} is the only way in; other modules only read the
 * totals through this interface, inside their own transaction.
 */
package com.memetrade.sitevisits.api;
