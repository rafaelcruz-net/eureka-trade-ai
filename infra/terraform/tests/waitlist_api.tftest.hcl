# The api behind the load balancer and the request for an invite (261221-site-comercial U5; security-design.md SD-6 and
# SD-7, NFR4.1, NFR5.1, NFR5.2, NFR8.1, NFR8.2). mock_provider: no AWS credential, account nor network call.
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

run "the_api_trusts_only_the_network_of_the_load_balancer" {
  command = plan

  assert {
    condition     = local.api_environment["TRUSTED_PROXIES"] == "10.40.0.0/24,10.40.4.0/24"
    error_message = "TRUSTED_PROXIES must be the two public subnets, with or without the site"
  }
  assert {
    condition     = !strcontains(local.api_environment["TRUSTED_PROXIES"], module.network.private_web_cidr)
    error_message = "the subnet of the web servers is not a proxy of the api"
  }
}

run "the_request_for_an_invite_is_off_by_default" {
  command = plan

  assert {
    condition     = local.api_environment["MEMETRADE_WAITLIST_ENABLED"] == "false" && !contains(keys(local.api_environment), "SITE_ORIGIN")
    error_message = "without the site the request is off and the api has no origin of the site"
  }
}

run "the_site_alone_does_not_turn_the_request_on" {
  command = plan
  variables {
    site_domain         = "example.com"
    site_hosted_zone_id = "Z0000000EXAMPLE"
    site_csp_path       = "./tests/fixtures/csp.json"
  }

  assert {
    condition     = local.api_environment["SITE_ORIGIN"] == "https://example.com" && local.api_environment["MEMETRADE_WAITLIST_ENABLED"] == "false"
    error_message = "SITE_ORIGIN must be the root domain and the request must stay off"
  }
}

run "the_request_turned_on_reaches_only_the_api" {
  command = plan
  variables {
    site_domain         = "example.com"
    site_hosted_zone_id = "Z0000000EXAMPLE"
    site_csp_path       = "./tests/fixtures/csp.json"
    waitlist_enabled    = true
  }

  assert {
    condition     = local.api_environment["MEMETRADE_WAITLIST_ENABLED"] == "true"
    error_message = "the flag turned on must reach the api"
  }
  assert {
    condition     = !contains(concat(keys(local.app_environment), keys(local.worker_environment)), "MEMETRADE_WAITLIST_ENABLED")
    error_message = "the route of the request exists only in the api"
  }
}

run "the_alarms_of_the_request_read_published_metrics" {
  command = plan

  assert {
    condition = toset([for name in module.observability.alarm_names : name if strcontains(name, "-waitlist-")]) == toset([
      "eureka-real-waitlist-ip-limit-high", "eureka-real-waitlist-new-requests-high",
      "eureka-real-waitlist-route-failing", "eureka-real-waitlist-purge-stale",
    ])
    error_message = "the four alarms of the request must exist, with or without the site"
  }
  assert {
    condition = (
      module.observability.app_metric_dimension_sets["waitlist_requests_total"] == tolist(["outcome"])
      && module.observability.app_metric_dimension_sets["waitlist_purge_runs_total"] == tolist(["result"])
      && module.observability.app_metric_dimension_sets["waitlist_new_requests_today"] == tolist([""])
      && length([for name in module.observability.app_metric_names : name if startswith(name, "waitlist_")]) == 3
    )
    error_message = "only the three metrics of the alarms leave the api, with the labels outcome and result"
  }
  assert {
    condition     = alltrue([for read in module.observability.alarm_metric_reads : read.actions[0] == "arn:aws:sns:us-east-1:111111111111:eureka-real-alarms" if strcontains(read.alarm, "-waitlist-")])
    error_message = "an alarm of the request does not notify the alarm topic"
  }
}

# 261229-cadastro-usuario U2 (NFR10.5): the purge of the e-mails of the invitations.
run "the_alarm_of_the_invitation_emails_reads_a_published_metric" {
  command = plan

  assert {
    condition     = toset([for name in module.observability.alarm_names : name if strcontains(name, "-invite-")]) == toset(["eureka-real-invite-email-purge-stale"])
    error_message = "the alarm of the purge of the e-mails must exist, with or without the site"
  }
  assert {
    condition = (
      module.observability.app_metric_dimension_sets["invite_email_purge_runs_total"] == tolist(["result"])
      && length([for name in module.observability.app_metric_names : name if startswith(name, "invite_")]) == 1
    )
    error_message = "only the count of the rounds leaves the api, with the label result"
  }
  assert {
    condition     = alltrue([for read in module.observability.alarm_metric_reads : read.metric == "invite_email_purge_runs_total" && read.breaching && read.period == 3600 && read.actions[0] == "arn:aws:sns:us-east-1:111111111111:eureka-real-alarms" if strcontains(read.alarm, "-invite-")])
    error_message = "the alarm reads another metric, stays quiet without data or does not notify the alarm topic"
  }
  assert {
    condition     = local.api_environment["SCHEDULER_POOL_SIZE"] == "27" && local.worker_environment["SCHEDULER_POOL_SIZE"] == "32"
    error_message = "the api needs 27 threads, one for the purge of the e-mails and one for the counts of accounts; the worker keeps its 32"
  }
}

# 261221-site-comercial U6 (OD-3): the count of visits.
run "the_alarms_of_the_visits_read_a_published_metric" {
  command = plan

  assert {
    condition = toset([for name in module.observability.alarm_names : name if strcontains(name, "-site-visits-")]) == toset([
      "eureka-real-site-visits-ip-limit-high", "eureka-real-site-visits-route-failing",
    ])
    error_message = "the two alarms of the count of visits must exist, with or without the site"
  }
  assert {
    condition = (
      module.observability.app_metric_dimension_sets["site_visits_total"] == tolist(["outcome"])
      && length([for name in module.observability.app_metric_names : name if startswith(name, "site_")]) == 1
    )
    error_message = "only the count of the calls leaves the api, with the label outcome"
  }
  assert {
    condition     = alltrue([for read in module.observability.alarm_metric_reads : read.metric == "site_visits_total" && !read.breaching && read.actions[0] == "arn:aws:sns:us-east-1:111111111111:eureka-real-alarms" if strcontains(read.alarm, "-site-visits-")])
    error_message = "an alarm of the visits reads another metric, fires without data or does not notify the alarm topic"
  }
}

# 261229-cadastro-usuario U3 (NFR10.1 to NFR10.3; SD-7): a stored CPF that could not be read, and the counts of the
# registration, without a person, an account nor a value in a label.
run "the_alarm_of_the_unreadable_cpf_reads_a_published_metric" {
  command = plan

  assert {
    condition     = toset([for name in module.observability.alarm_names : name if strcontains(name, "-registration-")]) == toset(["eureka-real-registration-cpf-unreadable"])
    error_message = "the alarm of the unreadable CPF must exist"
  }
  assert {
    condition = [
      for read in module.observability.alarm_metric_reads : "${read.namespace} ${read.metric} {${read.dimensions}} ${read.period} ${read.breaching} ${join(",", read.actions)}"
      if strcontains(read.alarm, "-registration-")
    ] == ["Eureka/App memetrade_registration_cpf_decrypt_failures_total {} 900 false arn:aws:sns:us-east-1:111111111111:eureka-real-alarms"]
    error_message = "the alarm must read the failures without a label, in 15 minutes, and stay quiet without data"
  }
  assert {
    condition = {
      for name, sets in module.observability.app_metric_dimension_sets : name => join(";", sets) if startswith(name, "memetrade_")
      } == {
      memetrade_registration_cpf_decrypt_failures_total = ""
      memetrade_account_standing_failures_total         = ""
      memetrade_registrations_completed_total           = "path"
      memetrade_registrations_refused_total             = "reason"
      memetrade_accounts                                = "state"
    }
    error_message = "only the five metrics of the registration leave the processes, with path, reason and state"
  }
}

# 261229-cadastro-usuario U4 (NFR10.7; RD-3): the failures to read the standing of an account, over the api and the worker.
run "the_alarm_of_the_unreadable_standing_reads_a_published_metric" {
  command = plan

  assert {
    condition     = toset([for name in module.observability.alarm_names : name if strcontains(name, "-account-standing-")]) == toset(["eureka-real-account-standing-unreadable"])
    error_message = "the alarm of the unreadable standing must exist"
  }
  assert {
    condition = [
      for read in module.observability.alarm_metric_reads : "${read.namespace} ${read.metric} {${read.dimensions}} ${read.period} ${read.breaching} ${join(",", read.actions)}"
      if strcontains(read.alarm, "-account-standing-")
    ] == ["Eureka/App memetrade_account_standing_failures_total {} 900 false arn:aws:sns:us-east-1:111111111111:eureka-real-alarms"]
    error_message = "the alarm must read the failures without a label, in 15 minutes, and stay quiet without data"
  }
}
