# 261201-bot-delete-discovery U4 (RD-6, SC-2; infrastructure-specification.md "Mudanças de configuração"; NFR10.2): the
# close requests of a stopped REAL bot come OFF by default in the api and the worker, never in app_environment; the
# worker has one scheduler thread and one connection more for the job of the closing (31 and 39); the instance class of
# the databases is checked in data_instance_class.tftest.hcl. mock_provider: no AWS credential, no account, no network
# call. Run from infra/terraform: terraform init -backend=false && terraform test

mock_provider "aws" {
  mock_data "aws_region" {
    defaults = { name = "sa-east-1" }
  }
  mock_data "aws_caller_identity" {
    defaults = { account_id = "111111111111" }
  }
  mock_data "aws_iam_policy_document" {
    defaults = { json = "{\"Version\":\"2012-10-17\",\"Statement\":[]}" }
  }
  mock_resource "aws_db_instance" {
    defaults = { master_user_secret = [{ secret_arn = "arn:aws:secretsmanager:sa-east-1:111111111111:secret:rds-master-AbCdEf", kms_key_id = "k", secret_status = "active" }] }
  }
  mock_resource "aws_vpc_endpoint" {
    defaults = { dns_entry = [{ dns_name = "vpce-1.kms.sa-east-1.vpce.amazonaws.com", hosted_zone_id = "Z" }] }
  }
}

variables {
  environment                  = "mainnet"
  account_id                   = "111111111111"
  region                       = "sa-east-1"
  zone                         = "sa-east-1a"
  zone_b                       = "sa-east-1b"
  initial_image_tag            = "3497b2bc49052f01adb93de7094a05880532222b"
  db_bootstrap_image_tag       = "3497b2bc49052f01adb93de7094a05880532222b"
  api_domain                   = "api.example.com"
  web_domain                   = "app.example.com"
  admin_domain                 = "admin.example.com"
  certificate_arn              = "arn:aws:acm:sa-east-1:111111111111:certificate/00000000-0000-0000-0000-000000000000"
  admin_wallet_addresses       = "11111111111111111111111111111111"
  legal_storage_location       = "x"
  legal_international_transfer = "x"
  legal_dpo_email              = "dpo@example.com"
  alarm_email                  = "founder@example.com"
  founder_user_id              = "8f1c2d3e-4b5a-4c6d-8e7f-901234567890"
}

run "close_requests_off_by_default" {
  command = plan

  assert {
    condition     = local.api_environment["MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED"] == "false"
    error_message = "the close requests must be off by default in the api"
  }
  assert {
    condition     = local.worker_environment["MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED"] == "false"
    error_message = "the close requests must be off by default in the worker"
  }
  assert {
    condition     = !contains(keys(local.app_environment), "MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED")
    error_message = "the flag of the close requests never goes to app_environment"
  }
  assert {
    condition     = local.worker_environment["SCHEDULER_POOL_SIZE"] == "32" && local.worker_environment["DB_POOL_MAX_SIZE"] == "40"
    error_message = "the worker needs 32 scheduler threads and 40 connections (SC-2; 261211-canvas-charts U1, NFR7.8)"
  }
}

run "close_requests_turned_on_in_both_containers" {
  command = plan

  variables {
    real_close_requests_enabled = true
  }

  assert {
    condition     = local.api_environment["MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED"] == "true" && local.worker_environment["MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED"] == "true"
    error_message = "the flag turned on reaches the api and the worker"
  }
}
