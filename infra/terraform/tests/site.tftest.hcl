# Offline checks of the commercial site (261221-site-comercial U5; security-design.md SD-1 to SD-4, NFR1.1 to NFR3.1):
# private bucket read only by the distribution, headers with the CSP of the build, methods, 404, no access log,
# certificate, DNS, alarm, and the two roles. mock_provider: the "apply" is simulated in memory, no AWS credential,
# account nor network call. Run from infra/terraform: terraform init -backend=false && terraform test

mock_provider "aws" {
  mock_data "aws_region" {
    defaults = { name = "us-east-1" }
  }
  mock_data "aws_caller_identity" {
    defaults = { account_id = "111111111111" }
  }
  mock_data "aws_iam_policy_document" {
    defaults = { json = "{\"Version\":\"2012-10-17\",\"Statement\":[]}" }
  }
  mock_resource "aws_s3_bucket" {
    defaults = { id = "eureka-real-site-111111111111", arn = "arn:aws:s3:::eureka-real-site-111111111111", bucket_regional_domain_name = "eureka-real-site-111111111111.s3.us-east-1.amazonaws.com" }
  }
  mock_resource "aws_cloudfront_distribution" {
    defaults = { id = "EDFDVBD6EXAMPLE", arn = "arn:aws:cloudfront::111111111111:distribution/EDFDVBD6EXAMPLE", domain_name = "d111111abcdef8.cloudfront.net", hosted_zone_id = "Z2FDTNDATAQYW2" }
  }
  mock_resource "aws_cloudfront_response_headers_policy" {
    defaults = { id = "headers-1" }
  }
  mock_resource "aws_cloudfront_cache_policy" {
    defaults = { id = "cache-1" }
  }
  mock_resource "aws_cloudfront_origin_access_control" {
    defaults = { id = "oac-1" }
  }
  mock_resource "aws_cloudfront_function" {
    defaults = { arn = "arn:aws:cloudfront::111111111111:function/eureka-real-site-redirect" }
  }
  mock_resource "aws_acm_certificate" {
    defaults = {
      arn = "arn:aws:acm:us-east-1:111111111111:certificate/00000000-0000-0000-0000-000000000001"
      domain_validation_options = [
        { domain_name = "example.com", resource_record_name = "_a.example.com.", resource_record_type = "CNAME", resource_record_value = "_x.acm-validations.aws." },
        { domain_name = "www.example.com", resource_record_name = "_b.www.example.com.", resource_record_type = "CNAME", resource_record_value = "_y.acm-validations.aws." },
      ]
    }
  }
  mock_resource "aws_db_instance" {
    defaults = { master_user_secret = [{ secret_arn = "arn:aws:secretsmanager:us-east-1:111111111111:secret:rds-master-AbCdEf", kms_key_id = "k", secret_status = "active" }] }
  }
  mock_resource "aws_vpc_endpoint" {
    defaults = { dns_entry = [{ dns_name = "vpce-1.kms.us-east-1.vpce.amazonaws.com", hosted_zone_id = "Z" }] }
  }
}

variables {
  name                     = "eureka-real"
  account_id               = "111111111111"
  environment              = "mainnet"
  domain                   = "example.com"
  hosted_zone_id           = "Z0000000EXAMPLE"
  csp_path                 = "./tests/fixtures/csp.json"
  api_origin               = "https://api.example.com"
  dns_enabled              = true
  github_repository        = "owner/repository"
  github_oidc_provider_arn = "arn:aws:iam::111111111111:oidc-provider/token.actions.githubusercontent.com"
  alarm_topic_arn          = "arn:aws:sns:us-east-1:111111111111:eureka-real-alarms"
}

run "the_bucket_is_private_and_keeps_replaced_files_for_90_days" {
  command = apply
  module {
    source = "./modules/site"
  }

  assert {
    condition     = aws_s3_bucket.site.bucket == "eureka-real-site-111111111111" && aws_s3_bucket.site.force_destroy != true
    error_message = "the bucket has another name or could be deleted with files inside"
  }
  assert {
    condition = (
      aws_s3_bucket_public_access_block.site.block_public_acls && aws_s3_bucket_public_access_block.site.block_public_policy
      && aws_s3_bucket_public_access_block.site.ignore_public_acls && aws_s3_bucket_public_access_block.site.restrict_public_buckets
    )
    error_message = "the bucket does not block every public access"
  }
  assert {
    condition     = one(one(aws_s3_bucket_server_side_encryption_configuration.site.rule).apply_server_side_encryption_by_default).sse_algorithm == "AES256"
    error_message = "the bucket is not encrypted with SSE-S3"
  }
  assert {
    condition     = aws_s3_bucket_versioning.site.versioning_configuration[0].status == "Enabled" && aws_s3_bucket_lifecycle_configuration.site.rule[0].noncurrent_version_expiration[0].noncurrent_days == 90
    error_message = "replaced versions must stay for 90 days"
  }
  assert {
    condition     = length(aws_s3_bucket_lifecycle_configuration.site.rule) == 1 && length(aws_s3_bucket_lifecycle_configuration.site.rule[0].expiration) == 0
    error_message = "a file in use never expires"
  }
}

run "only_the_distribution_reads_the_bucket" {
  command = apply
  module {
    source = "./modules/site"
  }

  assert {
    condition = jsonencode([for s in jsondecode(aws_s3_bucket_policy.site.policy).Statement : s if s.Effect == "Allow"]) == jsonencode([{
      Action    = "s3:GetObject"
      Condition = { StringEquals = { "AWS:SourceArn" = "arn:aws:cloudfront::111111111111:distribution/EDFDVBD6EXAMPLE" } }
      Effect    = "Allow"
      Principal = { Service = "cloudfront.amazonaws.com" }
      Resource  = "arn:aws:s3:::eureka-real-site-111111111111/*"
      Sid       = "OnlyThisDistributionReads"
    }])
    error_message = "somebody else than the distribution of the site may use the bucket"
  }
  assert {
    condition = anytrue([for s in jsondecode(aws_s3_bucket_policy.site.policy).Statement :
      s.Effect == "Deny" && s.Principal == "*" && s.Action == "s3:*" && try(s.Condition.Bool["aws:SecureTransport"], "") == "false" && length(s.Resource) == 2
    ])
    error_message = "the bucket accepts a request without HTTPS"
  }
  assert {
    condition     = aws_cloudfront_origin_access_control.site.signing_behavior == "always" && aws_cloudfront_origin_access_control.site.signing_protocol == "sigv4" && one(aws_cloudfront_distribution.site.origin).origin_access_control_id == "oac-1"
    error_message = "the distribution does not always sign its reads"
  }
}

run "every_answer_carries_the_headers_of_the_build" {
  command = apply
  module {
    source = "./modules/site"
  }

  assert {
    condition     = aws_cloudfront_response_headers_policy.site.security_headers_config[0].content_security_policy[0].content_security_policy == jsondecode(file("./tests/fixtures/csp.json")).policy
    error_message = "the CSP is not the policy of csp.json"
  }
  assert {
    condition = (
      aws_cloudfront_response_headers_policy.site.security_headers_config[0].referrer_policy[0].referrer_policy == "no-referrer"
      && aws_cloudfront_response_headers_policy.site.security_headers_config[0].strict_transport_security[0].access_control_max_age_sec == 31536000
      && aws_cloudfront_response_headers_policy.site.security_headers_config[0].strict_transport_security[0].include_subdomains == false
      && aws_cloudfront_response_headers_policy.site.security_headers_config[0].strict_transport_security[0].preload == false
    )
    error_message = "Referrer-Policy or Strict-Transport-Security differs from the design"
  }
  assert {
    condition = (
      aws_cloudfront_response_headers_policy.site.security_headers_config[0].content_security_policy[0].override
      && aws_cloudfront_response_headers_policy.site.security_headers_config[0].content_type_options[0].override
      && aws_cloudfront_response_headers_policy.site.security_headers_config[0].referrer_policy[0].override
      && aws_cloudfront_response_headers_policy.site.security_headers_config[0].strict_transport_security[0].override
      && one(aws_cloudfront_response_headers_policy.site.custom_headers_config[0].items).override
    )
    error_message = "a header of the origin could replace one of the policy"
  }
  assert {
    condition     = aws_cloudfront_distribution.site.default_cache_behavior[0].response_headers_policy_id == "headers-1" && length(aws_cloudfront_distribution.site.ordered_cache_behavior) == 0
    error_message = "an answer of the site leaves without the headers"
  }
}

run "the_permissions_policy_is_the_one_of_the_local_server" {
  command = apply
  module {
    source = "./modules/site"
  }

  assert {
    condition = one(aws_cloudfront_response_headers_policy.site.custom_headers_config[0].items).header == "Permissions-Policy" && one(aws_cloudfront_response_headers_policy.site.custom_headers_config[0].items).value == join(", ", [
      for m in regexall("'([a-z-]+)'", regex("(?s)NO_PERMISSIONS = \\[(.*?)\\]", file("../../apps/site/scripts/site-server.ts"))[0]) : "${m[0]}=()"
    ])
    error_message = "the Permissions-Policy differs from NO_PERMISSIONS of apps/site/scripts/site-server.ts"
  }
}

run "the_distribution_only_delivers_files_over_https" {
  command = apply
  module {
    source = "./modules/site"
  }

  assert {
    condition = (
      toset(aws_cloudfront_distribution.site.default_cache_behavior[0].allowed_methods) == toset(["GET", "HEAD"])
      && aws_cloudfront_distribution.site.default_cache_behavior[0].viewer_protocol_policy == "redirect-to-https"
      && aws_cloudfront_distribution.site.viewer_certificate[0].minimum_protocol_version == "TLSv1.2_2021"
      && aws_cloudfront_distribution.site.default_cache_behavior[0].compress
    )
    error_message = "methods, HTTPS, TLS version or compression differ from the design"
  }
  assert {
    condition     = aws_cloudfront_distribution.site.default_root_object == "index.html" && toset(aws_cloudfront_distribution.site.aliases) == toset(["example.com", "www.example.com"])
    error_message = "the first page or the hosts differ from the design"
  }
  assert {
    condition     = aws_cloudfront_distribution.site.price_class == "PriceClass_All" && aws_cloudfront_distribution.site.http_version == "http2and3" && aws_cloudfront_distribution.site.is_ipv6_enabled
    error_message = "the reach of the distribution differs from the design"
  }
  # The Cache-Control of each file decides: a floor or a default above zero would keep an old page.
  assert {
    condition     = aws_cloudfront_cache_policy.site.min_ttl == 0 && aws_cloudfront_cache_policy.site.default_ttl == 0 && aws_cloudfront_cache_policy.site.max_ttl == 31536000 && aws_cloudfront_distribution.site.default_cache_behavior[0].cache_policy_id == "cache-1"
    error_message = "the cache does not obey the Cache-Control of the files"
  }
}

# AC7.1.1: the code of the function is tested by scripts/site/redirect.test.mjs; here, that it reaches the distribution.
run "www_goes_to_the_root_domain_before_the_cache" {
  command = apply
  module {
    source = "./modules/site"
  }

  assert {
    condition = (
      length(aws_cloudfront_distribution.site.default_cache_behavior[0].function_association) == 1
      && one(aws_cloudfront_distribution.site.default_cache_behavior[0].function_association).event_type == "viewer-request"
      && one(aws_cloudfront_distribution.site.default_cache_behavior[0].function_association).function_arn == "arn:aws:cloudfront::111111111111:function/eureka-real-site-redirect"
    )
    error_message = "the distribution does not run the redirect on every request of the visitor"
  }
  assert {
    condition     = aws_cloudfront_function.redirect.publish && aws_cloudfront_function.redirect.runtime == "cloudfront-js-2.0"
    error_message = "the redirect is not published or runs on another runtime"
  }
  assert {
    condition     = strcontains(aws_cloudfront_function.redirect.code, "var SITE_DOMAIN = 'example.com';") && !strcontains(aws_cloudfront_function.redirect.code, "'__SITE_DOMAIN__'")
    error_message = "the redirect does not carry the root domain"
  }
}

run "a_path_that_does_not_exist_is_a_plain_404" {
  command = apply
  module {
    source = "./modules/site"
  }

  assert {
    condition = (
      toset([for e in aws_cloudfront_distribution.site.custom_error_response : e.error_code]) == toset([403, 404])
      && alltrue([for e in aws_cloudfront_distribution.site.custom_error_response : e.response_code == 404 && e.response_page_path == "/404.txt"])
    )
    error_message = "403 and 404 must both become a 404 with /404.txt"
  }
  assert {
    condition     = aws_s3_object.not_found.key == "404.txt" && aws_s3_object.not_found.content == "Not found\n" && aws_s3_object.not_found.content_type == "text/plain; charset=utf-8"
    error_message = "404.txt differs from the design"
  }
}

# NFR3.1: an access log would keep the IP of each visitor.
run "no_access_log" {
  command = apply
  module {
    source = "./modules/site"
  }

  assert {
    condition     = length(aws_cloudfront_distribution.site.logging_config) == 0
    error_message = "the distribution writes an access log"
  }
  assert {
    condition = aws_cloudfront_distribution.site.default_cache_behavior[0].realtime_log_config_arn == null && length(flatten([for f in fileset("./modules/site", "*.tf") : regexall(
      "resource \"(?:aws_s3_bucket_logging|aws_cloudfront_realtime_log_config|aws_cloudwatch_log_delivery[a-z_]*)\"", file("./modules/site/${f}")
    )])) == 0
    error_message = "the module of the site creates an access log"
  }
}

run "certificate_and_addresses" {
  command = apply
  module {
    source = "./modules/site"
  }

  assert {
    condition     = aws_acm_certificate.site.domain_name == "example.com" && toset(aws_acm_certificate.site.subject_alternative_names) == toset(["www.example.com"]) && aws_acm_certificate.site.validation_method == "DNS"
    error_message = "the certificate must cover the root domain and www, validated by DNS"
  }
  assert {
    condition     = aws_route53_record.validation["root"].name == "_a.example.com." && aws_route53_record.validation["www"].name == "_b.www.example.com." && aws_route53_record.validation["www"].records == toset(["_y.acm-validations.aws."])
    error_message = "a validation record is not the one of its host"
  }
  assert {
    condition = (
      toset([for r in aws_route53_record.address : "${r.name} ${r.type}"]) == toset(["example.com A", "example.com AAAA", "www.example.com A", "www.example.com AAAA"])
      && alltrue([for r in aws_route53_record.address : r.zone_id == "Z0000000EXAMPLE" && r.alias[0].name == "d111111abcdef8.cloudfront.net"])
    )
    error_message = "the root domain and www must point to the distribution, in IPv4 and IPv6"
  }
}

run "dns_off_removes_only_the_addresses" {
  command = apply
  module {
    source = "./modules/site"
  }
  variables {
    dns_enabled = false
  }

  assert {
    condition     = length(aws_route53_record.address) == 0
    error_message = "with the DNS off no address may stay"
  }
  assert {
    condition     = length(aws_route53_record.validation) == 2 && aws_cloudfront_distribution.site.enabled
    error_message = "the DNS off must keep the certificate and the distribution"
  }
}

# Review R-05: without Region = Global the alarm would never see a value.
run "alarm_of_the_site" {
  command = apply
  module {
    source = "./modules/site"
  }

  assert {
    condition = (
      aws_cloudwatch_metric_alarm.site_5xx.alarm_name == "eureka-real-site-5xx"
      && aws_cloudwatch_metric_alarm.site_5xx.namespace == "AWS/CloudFront"
      && aws_cloudwatch_metric_alarm.site_5xx.metric_name == "5xxErrorRate"
      && aws_cloudwatch_metric_alarm.site_5xx.dimensions == tomap({ DistributionId = "EDFDVBD6EXAMPLE", Region = "Global" })
    )
    error_message = "the alarm does not read the 5xx rate of this distribution"
  }
  assert {
    condition = (
      aws_cloudwatch_metric_alarm.site_5xx.statistic == "Average"
      && aws_cloudwatch_metric_alarm.site_5xx.threshold == 5
      && aws_cloudwatch_metric_alarm.site_5xx.comparison_operator == "GreaterThanThreshold"
      && aws_cloudwatch_metric_alarm.site_5xx.period == 300
      && aws_cloudwatch_metric_alarm.site_5xx.evaluation_periods == 2
      && aws_cloudwatch_metric_alarm.site_5xx.treat_missing_data == "notBreaching"
      && aws_cloudwatch_metric_alarm.site_5xx.alarm_actions == toset(["arn:aws:sns:us-east-1:111111111111:eureka-real-alarms"])
      && strcontains(aws_cloudwatch_metric_alarm.site_5xx.alarm_description, "docs/runbooks/site-publication.md")
    )
    error_message = "the limit, the window, the topic or the runbook of the alarm differs from the design"
  }
}

run "publish_role_reaches_only_the_site" {
  command = apply
  module {
    source = "./modules/site"
  }

  assert {
    condition = jsondecode(aws_iam_role.publish.assume_role_policy).Statement[0].Condition.StringEquals == {
      "token.actions.githubusercontent.com:aud" = "sts.amazonaws.com"
      "token.actions.githubusercontent.com:sub" = "repo:owner/repository:environment:mainnet"
    }
    error_message = "the role trusts something else than a job of this repository in the Environment mainnet"
  }
  assert {
    condition = (
      length(jsondecode(aws_iam_role.publish.assume_role_policy).Statement) == 1
      && jsondecode(aws_iam_role.publish.assume_role_policy).Statement[0].Action == "sts:AssumeRoleWithWebIdentity"
      && jsondecode(aws_iam_role.publish.assume_role_policy).Statement[0].Principal.Federated == var.github_oidc_provider_arn
    )
    error_message = "the role can be assumed by another way than the OIDC of GitHub"
  }
  # Every allowed action with its resource, and nothing else (no delete: old files stay for the rollback).
  assert {
    condition = toset(flatten([for s in jsondecode(aws_iam_role_policy.publish.policy).Statement : [for a in s.Action : [for r in s.Resource : "${a} ${r}"]] if s.Effect == "Allow"])) == toset([
      "s3:ListBucket arn:aws:s3:::eureka-real-site-111111111111",
      "s3:GetObject arn:aws:s3:::eureka-real-site-111111111111/*",
      "s3:PutObject arn:aws:s3:::eureka-real-site-111111111111/*",
      "cloudfront:CreateInvalidation arn:aws:cloudfront::111111111111:distribution/EDFDVBD6EXAMPLE",
      "cloudfront:GetInvalidation arn:aws:cloudfront::111111111111:distribution/EDFDVBD6EXAMPLE",
      "cloudfront:GetResponseHeadersPolicy arn:aws:cloudfront::111111111111:response-headers-policy/headers-1",
    ])
    error_message = "the publish role allows something outside the design"
  }
  assert {
    condition = toset(flatten([for s in jsondecode(aws_iam_role_policy.publish.policy).Statement : s.Action if s.Effect == "Deny" && s.Resource == ["*"]])) == toset([
      "kms:*", "secretsmanager:*", "iam:*", "ecs:*", "ecr:*", "sts:AssumeRole",
    ])
    error_message = "the explicit refusal of the publish role differs from the design"
  }
}

run "the_deploy_role_of_the_app_gains_nothing" {
  command = apply
  module {
    source = "./modules/delivery"
  }
  variables {
    create_github_oidc_provider = true
    cluster_name                = "eureka-real"
    passable_role_arns          = ["arn:aws:iam::111111111111:role/eureka-real-api-worker-exec"]
    founder_only_role_arns      = ["arn:aws:iam::111111111111:role/eureka-real-txsigner"]
    txsigner_security_group_id  = "sg-t"
  }

  assert {
    condition     = length(regexall("s3:|cloudfront:|-site-", aws_iam_role_policy.deploy.policy)) == 0
    error_message = "the deploy role of the app reaches the site"
  }
}

run "the_root_shows_the_values_github_needs" {
  command = plan
  variables {
    region                       = "us-east-1"
    zone                         = "us-east-1a"
    zone_b                       = "us-east-1b"
    initial_image_tag            = "3497b2bc49052f01adb93de7094a05880532222b"
    db_bootstrap_image_tag       = "3497b2bc49052f01adb93de7094a05880532222b"
    api_domain                   = "api.example.com"
    web_domain                   = "app.example.com"
    admin_domain                 = "admin.example.com"
    certificate_arn              = "arn:aws:acm:us-east-1:111111111111:certificate/00000000-0000-0000-0000-000000000000"
    admin_wallet_addresses       = "11111111111111111111111111111111"
    legal_storage_location       = "x"
    legal_international_transfer = "x"
    legal_dpo_email              = "dpo@example.com"
    alarm_email                  = "founder@example.com"
    alarm_topic_arn              = null
    founder_user_id              = "8f1c2d3e-4b5a-4c6d-8e7f-901234567890"
    site_domain                  = "example.com"
    site_hosted_zone_id          = "Z0000000EXAMPLE"
    site_csp_path                = "./tests/fixtures/csp.json"
  }

  assert {
    condition = output.github_site_repository_variables == tomap({
      SITE_API_ORIGIN = "https://api.example.com"
      SITE_APP_ORIGIN = "https://app.example.com"
      SITE_URL        = "https://example.com"
    })
    error_message = "the repository variables of the site differ from the design"
  }
  assert {
    condition     = length(setintersection(keys(output.github_environment_variables), ["SITE_PUBLISH_ROLE_ARN", "SITE_BUCKET", "SITE_DISTRIBUTION_ID", "SITE_HEADERS_POLICY_ID"])) == 4
    error_message = "a variable of the site is missing from the Environment list"
  }
  assert {
    condition     = aws_budgets_budget.monthly[0].limit_amount == "400" && toset([for n in aws_budgets_budget.monthly[0].notification : n.threshold]) == toset([80, 100])
    error_message = "the budget must be US$ 400 with warnings at 80% and 100%"
  }
}
