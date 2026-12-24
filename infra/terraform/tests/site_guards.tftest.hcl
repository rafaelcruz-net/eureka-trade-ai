# What the plan refuses (261221-site-comercial U5; security-design.md SD-1 and SD-6, NFR1.2, NFR5.2, NFR10.3, NFR11.3):
# the site is off by default and reads no csp.json; an incomplete, wrong or misplaced configuration fails; each wrong
# csp.json of tests/fixtures/ fails. mock_provider: no AWS credential, account nor network call.
# Run from infra/terraform: terraform init -backend=false && terraform test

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
  mock_resource "aws_db_instance" {
    defaults = { master_user_secret = [{ secret_arn = "arn:aws:secretsmanager:us-east-1:111111111111:secret:rds-master-AbCdEf", kms_key_id = "k", secret_status = "active" }] }
  }
  mock_resource "aws_vpc_endpoint" {
    defaults = { dns_entry = [{ dns_name = "vpce-1.kms.us-east-1.vpce.amazonaws.com", hosted_zone_id = "Z" }] }
  }
}

variables {
  # The root.
  environment                  = "mainnet"
  account_id                   = "111111111111"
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
  founder_user_id              = "8f1c2d3e-4b5a-4c6d-8e7f-901234567890"
  alarm_topic_arn              = "arn:aws:sns:us-east-1:111111111111:eureka-real-alarms"

  # The module of the site, for the cases of csp.json.
  name                     = "eureka-real"
  domain                   = "example.com"
  hosted_zone_id           = "Z0000000EXAMPLE"
  csp_path                 = "./tests/fixtures/csp.json"
  api_origin               = "https://api.example.com"
  dns_enabled              = true
  github_repository        = "owner/repository"
  github_oidc_provider_arn = "arn:aws:iam::111111111111:oidc-provider/token.actions.githubusercontent.com"
}

run "no_site_by_default" {
  command = plan
  assert {
    condition     = length(module.site) == 0
    error_message = "the site must not exist without its variables"
  }
  assert {
    condition     = length(output.github_site_repository_variables) == 0 && length([for key in keys(output.github_environment_variables) : key if startswith(key, "SITE_")]) == 0
    error_message = "no variable of the site may be shown without the site"
  }
}

run "refuses_an_incomplete_configuration" {
  command = plan
  variables {
    site_domain         = "example.com"
    site_hosted_zone_id = "Z0000000EXAMPLE"
  }
  expect_failures = [var.site_domain]
}

run "refuses_a_domain_with_www" {
  command = plan
  variables {
    site_domain         = "www.example.com"
    site_hosted_zone_id = "Z0000000EXAMPLE"
    site_csp_path       = "./tests/fixtures/csp.json"
  }
  expect_failures = [var.site_domain]
}

run "refuses_the_site_outside_the_mainnet" {
  command = plan
  variables {
    environment         = "devnet"
    site_domain         = "example.com"
    site_hosted_zone_id = "Z0000000EXAMPLE"
    site_csp_path       = "./tests/fixtures/csp.json"
  }
  expect_failures = [var.site_domain]
}

run "refuses_the_site_in_another_region" {
  command = plan
  variables {
    region              = "sa-east-1"
    site_domain         = "example.com"
    site_hosted_zone_id = "Z0000000EXAMPLE"
    site_csp_path       = "./tests/fixtures/csp.json"
  }
  expect_failures = [var.site_domain]
}

run "refuses_the_request_for_an_invite_without_the_site" {
  command = plan
  variables {
    waitlist_enabled = true
  }
  expect_failures = [var.waitlist_enabled]
}

# The policy matches the hash, so only the format of the hash can stop the origin hidden in it.
run "refuses_a_hash_that_carries_another_origin" {
  command = plan
  module {
    source = "./modules/site"
  }
  variables {
    csp_path = "./tests/fixtures/csp-hash-with-quote.json"
  }
  expect_failures = [aws_cloudfront_response_headers_policy.site]
}

run "refuses_a_foreign_origin" {
  command = plan
  module {
    source = "./modules/site"
  }
  variables {
    csp_path = "./tests/fixtures/csp-foreign-origin.json"
  }
  expect_failures = [aws_cloudfront_response_headers_policy.site]
}

run "refuses_a_missing_directive" {
  command = plan
  module {
    source = "./modules/site"
  }
  variables {
    csp_path = "./tests/fixtures/csp-missing-directive.json"
  }
  expect_failures = [aws_cloudfront_response_headers_policy.site]
}

run "refuses_unsafe_inline" {
  command = plan
  module {
    source = "./modules/site"
  }
  variables {
    csp_path = "./tests/fixtures/csp-unsafe-inline.json"
  }
  expect_failures = [aws_cloudfront_response_headers_policy.site]
}

run "refuses_the_csp_of_another_api" {
  command = plan
  module {
    source = "./modules/site"
  }
  variables {
    csp_path = "./tests/fixtures/csp-other-api.json"
  }
  expect_failures = [aws_cloudfront_response_headers_policy.site]
}
