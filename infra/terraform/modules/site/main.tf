# Commercial site (261221-site-comercial U5; security-design.md SD-1 to SD-4): static files in a private bucket, served
# only by one CloudFront distribution with the CSP the build of the site computed. Off by default: the root creates this
# module only with site_domain. Applied by the founder with MFA; files are published by .github/workflows/site-publish.yml
# with the role of publish.tf. Runbook: docs/runbooks/site-publication.md.

terraform {
  required_providers {
    aws = { source = "hashicorp/aws" }
  }
}

variable "name" {
  type = string
}

variable "account_id" {
  type = string
}

variable "environment" {
  description = "GitHub Environment the publish role trusts"
  type        = string
}

variable "domain" {
  description = "Root domain of the site, without https:// and without www"
  type        = string
}

variable "hosted_zone_id" {
  description = "Route 53 zone of the root domain, in this account"
  type        = string
}

variable "csp_path" {
  description = "Path of the csp.json written by the build of apps/site (contract C8)"
  type        = string
}

variable "api_origin" {
  description = "https origin of the api of this environment, the only one the page may call"
  type        = string
}

variable "dns_enabled" {
  description = "false removes only the A and AAAA records of the root domain and of www"
  type        = bool
}

variable "github_repository" {
  type = string
}

variable "github_oidc_provider_arn" {
  type = string
}

variable "alarm_topic_arn" {
  type = string
}

locals {
  # SD-1: the policy comes from the build and is never copied by hand. The directives are repeated here on purpose: when
  # the build changes the shape of the policy, the plan stops until someone reviews it.
  csp        = jsondecode(file(var.csp_path))
  csp_policy = try(tostring(local.csp.policy), "")
  csp_hashes = try([for hash in local.csp.scriptHashes : tostring(hash)], [""])
  csp_expected = join("; ", [
    "default-src 'self'",
    join(" ", concat(["script-src 'self'"], [for hash in local.csp_hashes : "'${hash}'"])),
    "style-src 'self'",
    "font-src 'self'",
    "img-src 'self'",
    "connect-src 'self' ${var.api_origin}",
    "form-action 'none'",
    "frame-ancestors 'none'",
    "base-uri 'none'",
    "object-src 'none'",
  ])

  # The same list as NO_PERMISSIONS of apps/site/scripts/site-server.ts (compared by site.tftest.hcl).
  denied_features = [
    "accelerometer", "camera", "display-capture", "geolocation", "gyroscope", "magnetometer", "microphone", "midi",
    "payment", "usb",
  ]

  runbook = "docs/runbooks/site-publication.md"
}

# --- Files --------------------------------------------------------------------------------------------------------

resource "aws_s3_bucket" "site" {
  # checkov:skip=CKV_AWS_18:NFR3.1: an access log would keep the IP of each visitor.
  # checkov:skip=CKV_AWS_144:Budget: the build of any commit recreates every file; no replica in another region.
  # checkov:skip=CKV_AWS_145:Public files: SSE-S3 is enough, and a customer key would cost more than the site.
  # checkov:skip=CKV2_AWS_62:No consumer of object events.
  # No force_destroy: AWS refuses to delete the bucket while it holds files.
  bucket = "${var.name}-site-${var.account_id}"
}

resource "aws_s3_bucket_public_access_block" "site" {
  bucket                  = aws_s3_bucket.site.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_server_side_encryption_configuration" "site" {
  bucket = aws_s3_bucket.site.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}

resource "aws_s3_bucket_versioning" "site" {
  bucket = aws_s3_bucket.site.id
  versioning_configuration {
    status = "Enabled"
  }
}

resource "aws_s3_bucket_lifecycle_configuration" "site" {
  bucket     = aws_s3_bucket.site.id
  depends_on = [aws_s3_bucket_versioning.site]
  rule {
    id     = "expire-replaced-versions-after-90-days"
    status = "Enabled"
    filter {}
    noncurrent_version_expiration {
      noncurrent_days = 90
    }
    abort_incomplete_multipart_upload {
      days_after_initiation = 7
    }
  }
}

resource "aws_s3_bucket_policy" "site" {
  bucket = aws_s3_bucket.site.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "OnlyThisDistributionReads"
        Effect    = "Allow"
        Principal = { Service = "cloudfront.amazonaws.com" }
        Action    = "s3:GetObject"
        Resource  = "${aws_s3_bucket.site.arn}/*"
        Condition = { StringEquals = { "AWS:SourceArn" = aws_cloudfront_distribution.site.arn } }
      },
      {
        Sid       = "TlsOnly"
        Effect    = "Deny"
        Principal = "*"
        Action    = "s3:*"
        Resource  = [aws_s3_bucket.site.arn, "${aws_s3_bucket.site.arn}/*"]
        Condition = { Bool = { "aws:SecureTransport" = "false" } }
      },
    ]
  })
  depends_on = [aws_s3_bucket_public_access_block.site]
}

# The body of every 404. The site has no error page of its own.
resource "aws_s3_object" "not_found" {
  bucket        = aws_s3_bucket.site.id
  key           = "404.txt"
  content       = "Not found\n"
  content_type  = "text/plain; charset=utf-8"
  cache_control = "no-cache"
}

# --- Delivery -----------------------------------------------------------------------------------------------------

resource "aws_cloudfront_origin_access_control" "site" {
  name                              = "${var.name}-site"
  description                       = "Only the distribution of the site reads its bucket"
  origin_access_control_origin_type = "s3"
  signing_behavior                  = "always"
  signing_protocol                  = "sigv4"
}

# The fixed name lets the founder find it; the publication reads it by id and stops when its CSP is not the build's.
resource "aws_cloudfront_response_headers_policy" "site" {
  # checkov:skip=CKV_AWS_259:HSTS of 1 year is on; subdomains and preload stay out because the domain has other hosts (NFR1.5).
  name    = "${var.name}-site"
  comment = "Security headers of the commercial site; the CSP comes from the csp.json of the build"

  security_headers_config {
    content_security_policy {
      content_security_policy = local.csp_policy
      override                = true
    }
    content_type_options {
      override = true
    }
    referrer_policy {
      referrer_policy = "no-referrer"
      override        = true
    }
    # Neither subdomains nor preload: the domain has other hosts.
    strict_transport_security {
      access_control_max_age_sec = 31536000
      include_subdomains         = false
      preload                    = false
      override                   = true
    }
  }

  custom_headers_config {
    items {
      header   = "Permissions-Policy"
      value    = join(", ", [for feature in local.denied_features : "${feature}=()"])
      override = true
    }
  }

  lifecycle {
    precondition {
      condition     = alltrue([for hash in local.csp_hashes : can(regex("^sha256-[A-Za-z0-9+/]{43}=$", hash))])
      error_message = "csp.json: every item of scriptHashes must be sha256- and the 44 characters of a SHA-256 in base64."
    }
    precondition {
      condition     = try(tostring(local.csp.apiOrigin), "") == var.api_origin
      error_message = "csp.json: apiOrigin is not the origin of the api of this environment (${var.api_origin}). Build the site with SITE_API_ORIGIN set to it."
    }
    precondition {
      condition     = local.csp_policy == local.csp_expected
      error_message = "csp.json: the policy is not the one of the contract C8 for its hashes and the api of this environment."
    }
  }
}

# Obeys the Cache-Control of each file: assets/ for one year, the page asked again every time.
resource "aws_cloudfront_cache_policy" "site" {
  name        = "${var.name}-site"
  comment     = "The Cache-Control of each file decides; nothing of the visitor enters the key"
  min_ttl     = 0
  default_ttl = 0
  max_ttl     = 31536000

  parameters_in_cache_key_and_forwarded_to_origin {
    enable_accept_encoding_brotli = true
    enable_accept_encoding_gzip   = true
    cookies_config {
      cookie_behavior = "none"
    }
    headers_config {
      header_behavior = "none"
    }
    query_strings_config {
      query_string_behavior = "none"
    }
  }
}

# Tested with node:test over this same file (scripts/site/redirect.test.mjs).
resource "aws_cloudfront_function" "redirect" {
  name    = "${var.name}-site-redirect"
  comment = "Every host other than the root domain goes to it"
  runtime = "cloudfront-js-2.0"
  publish = true
  code    = replace(file("${path.module}/redirect.js"), "__SITE_DOMAIN__", var.domain)
}

resource "aws_cloudfront_distribution" "site" {
  # checkov:skip=CKV_AWS_68:Budget: static page without a WAF, accepted risk (security-requirements.md, Conformidade).
  # checkov:skip=CKV2_AWS_47:No WAF (above) and no server behind the distribution: Log4j does not apply to static files.
  # checkov:skip=CKV_AWS_86:NFR3.1: an access log would keep the IP of each visitor.
  # checkov:skip=CKV_AWS_310:Budget: one bucket in one region; the build of any commit recreates every file.
  # checkov:skip=CKV_AWS_374:Open public: the page is for visitors of any country.
  comment             = "Commercial site ${var.domain}"
  enabled             = true
  is_ipv6_enabled     = true
  http_version        = "http2and3"
  price_class         = "PriceClass_All" # The cheaper classes leave South America out.
  default_root_object = "index.html"
  aliases             = [var.domain, "www.${var.domain}"]

  origin {
    origin_id                = "site"
    domain_name              = aws_s3_bucket.site.bucket_regional_domain_name
    origin_access_control_id = aws_cloudfront_origin_access_control.site.id
  }

  default_cache_behavior {
    target_origin_id           = "site"
    allowed_methods            = ["GET", "HEAD"]
    cached_methods             = ["GET", "HEAD"]
    viewer_protocol_policy     = "redirect-to-https"
    compress                   = true
    cache_policy_id            = aws_cloudfront_cache_policy.site.id
    response_headers_policy_id = aws_cloudfront_response_headers_policy.site.id

    function_association {
      event_type   = "viewer-request"
      function_arn = aws_cloudfront_function.redirect.arn
    }
  }

  # The distribution may not list the bucket, so S3 answers 403 for a file that does not exist.
  dynamic "custom_error_response" {
    for_each = [403, 404]
    content {
      error_code            = custom_error_response.value
      response_code         = 404
      response_page_path    = "/${aws_s3_object.not_found.key}"
      error_caching_min_ttl = 60
    }
  }

  viewer_certificate {
    acm_certificate_arn      = aws_acm_certificate_validation.site.certificate_arn
    minimum_protocol_version = "TLSv1.2_2021"
    ssl_support_method       = "sni-only"
  }

  restrictions {
    geo_restriction {
      restriction_type = "none"
    }
  }
}

# --- Health -------------------------------------------------------------------------------------------------------

resource "aws_cloudwatch_metric_alarm" "site_5xx" {
  alarm_name          = "${var.name}-site-5xx"
  alarm_description   = "More than 5% of the answers of the commercial site were 5xx for 10 minutes (medium). Runbook: ${local.runbook}, Alarmes."
  namespace           = "AWS/CloudFront"
  metric_name         = "5xxErrorRate"
  dimensions          = { DistributionId = aws_cloudfront_distribution.site.id, Region = "Global" }
  statistic           = "Average"
  period              = 300
  evaluation_periods  = 2
  threshold           = 5
  comparison_operator = "GreaterThanThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [var.alarm_topic_arn]
}

output "bucket" {
  value = aws_s3_bucket.site.bucket
}

output "distribution_id" {
  value = aws_cloudfront_distribution.site.id
}

output "headers_policy_id" {
  value = aws_cloudfront_response_headers_policy.site.id
}
