# The registration of a person (261229-cadastro-usuario U3; security-design.md SD-5, NFR8.1): off by default and, on or
# off, with one value for the api and the worker. mock_provider: no AWS credential, account nor network call.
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
}

run "the_registration_is_off_by_default" {
  command = plan

  assert {
    condition     = local.app_environment["MEMETRADE_REGISTRATION_ENABLED"] == "false"
    error_message = "the registration must be off by default in the api and the worker"
  }
}

run "the_registration_turned_on_reaches_the_api_and_the_worker_with_one_value" {
  command = plan
  variables {
    registration_enabled = true
  }

  assert {
    condition     = local.app_environment["MEMETRADE_REGISTRATION_ENABLED"] == "true"
    error_message = "the flag turned on must reach both containers"
  }
  # A second definition in the block of one container would win over the common one and set them apart.
  assert {
    condition     = !contains(concat(keys(local.api_environment), keys(local.worker_environment)), "MEMETRADE_REGISTRATION_ENABLED")
    error_message = "the flag of the registration exists only in app_environment, so the api and the worker never differ"
  }
}
