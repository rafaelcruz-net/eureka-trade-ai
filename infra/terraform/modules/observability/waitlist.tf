# Alarms of the request for an invite of the commercial site (261221-site-comercial U5; SD-7, NFR8.1). The same names,
# thresholds and windows as infra/observability/waitlist-alerts.yml (Prometheus, checked by promtool);
# WaitlistAlarmParityTest compares both files. The metrics reach Eureka/App through the allow-list of app-metrics.tf with
# the labels outcome and result only, never an e-mail nor an address. They exist with or without the site: with the route
# off the counts stay at zero, and the purge runs all the same.

resource "aws_cloudwatch_metric_alarm" "waitlist_ip_limit_high" {
  alarm_name          = "${var.name}-waitlist-ip-limit-high"
  alarm_description   = "More than 100 requests for an invite were refused by the limit per origin in 1 hour (medium). Runbook: docs/runbooks/site-publication.md, Alarmes."
  namespace           = local.app_metrics_namespace
  metric_name         = "waitlist_requests_total"
  dimensions          = { outcome = "ip_limit" }
  statistic           = "Sum"
  period              = 3600
  evaluation_periods  = 1
  threshold           = 100
  comparison_operator = "GreaterThanThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [var.alarm_topic_arn]
}

resource "aws_cloudwatch_metric_alarm" "waitlist_new_requests_high" {
  alarm_name          = "${var.name}-waitlist-new-requests-high"
  alarm_description   = "More than 100 new requests for an invite today, in UTC (medium). Runbook: docs/runbooks/site-publication.md, Alarmes."
  namespace           = local.app_metrics_namespace
  metric_name         = "waitlist_new_requests_today"
  statistic           = "Maximum"
  period              = 300
  evaluation_periods  = 1
  threshold           = 100
  comparison_operator = "GreaterThanThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [var.alarm_topic_arn]
}

resource "aws_cloudwatch_metric_alarm" "waitlist_route_failing" {
  alarm_name          = "${var.name}-waitlist-route-failing"
  alarm_description   = "The route of the request for an invite failed 5 or more times in 1 hour (medium). Runbook: docs/runbooks/site-publication.md, Alarmes."
  namespace           = local.app_metrics_namespace
  metric_name         = "waitlist_requests_total"
  dimensions          = { outcome = "failure" }
  statistic           = "Sum"
  period              = 3600
  evaluation_periods  = 1
  threshold           = 5
  comparison_operator = "GreaterThanOrEqualToThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [var.alarm_topic_arn]
}

# The Prometheus rule compares an instant with the current time, which a simple alarm cannot do: here, 3 hours in a row
# without a successful round. Missing data is breaching, so it also fires with the api down (accepted, NFR8.1) and
# between the apply and the first round the agent sees (runbook).
resource "aws_cloudwatch_metric_alarm" "waitlist_purge_stale" {
  alarm_name          = "${var.name}-waitlist-purge-stale"
  alarm_description   = "The purge of the requests for an invite has not succeeded for 3 hours; a request may outlive its 90 days (medium). Runbook: docs/runbooks/site-publication.md, Alarmes."
  namespace           = local.app_metrics_namespace
  metric_name         = "waitlist_purge_runs_total"
  dimensions          = { result = "success" }
  statistic           = "Sum"
  period              = 3600
  evaluation_periods  = 3
  threshold           = 1
  comparison_operator = "LessThanThreshold"
  treat_missing_data  = "breaching"
  alarm_actions       = [var.alarm_topic_arn]
}

# 261229-cadastro-usuario U2 (BR6.1, NFR10.5): the same alarm for the purge of the e-mails of the ended invitations. It is
# born fired and stays so until the image that has this purge is in service, and again during a rollback to the previous
# image (runbook).
resource "aws_cloudwatch_metric_alarm" "invite_email_purge_stale" {
  alarm_name          = "${var.name}-invite-email-purge-stale"
  alarm_description   = "The purge of the e-mails of the invitations has not succeeded for 3 hours; an e-mail may outlive its 24 hours (medium). Runbook: docs/runbooks/site-publication.md, Alarmes."
  namespace           = local.app_metrics_namespace
  metric_name         = "invite_email_purge_runs_total"
  dimensions          = { result = "success" }
  statistic           = "Sum"
  period              = 3600
  evaluation_periods  = 3
  threshold           = 1
  comparison_operator = "LessThanThreshold"
  treat_missing_data  = "breaching"
  alarm_actions       = [var.alarm_topic_arn]
}

# 261229-cadastro-usuario U3 (NFR10.1, SD-7): one failure to read a stored CPF is enough. Missing data does not alarm: the
# api that is down has metrics-absent-api.
resource "aws_cloudwatch_metric_alarm" "registration_cpf_unreadable" {
  alarm_name          = "${var.name}-registration-cpf-unreadable"
  alarm_description   = "A stored CPF could not be read in the last 15 minutes (high): wrong key or changed value; do NOT change the key. Runbook: docs/runbooks/cadastro-publicacao.md."
  namespace           = local.app_metrics_namespace
  metric_name         = "memetrade_registration_cpf_decrypt_failures_total"
  statistic           = "Sum"
  period              = 900
  evaluation_periods  = 1
  threshold           = 0
  comparison_operator = "GreaterThanThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [var.alarm_topic_arn]
}

# 261229-cadastro-usuario U4 (NFR10.7, RD-3): 3 failures to read the standing of an account, added over the api and the
# worker, which publish the same metric without a label. Missing data does not alarm: a process that is down has its own
# metrics-absent alarm.
resource "aws_cloudwatch_metric_alarm" "account_standing_unreadable" {
  alarm_name          = "${var.name}-account-standing-unreadable"
  alarm_description   = "The standing of an account could not be read 3 or more times in 15 minutes (high): guest routes and purchases are refused. Runbook: docs/runbooks/cadastro-publicacao.md."
  namespace           = local.app_metrics_namespace
  metric_name         = "memetrade_account_standing_failures_total"
  statistic           = "Sum"
  period              = 900
  evaluation_periods  = 1
  threshold           = 3
  comparison_operator = "GreaterThanOrEqualToThreshold"
  treat_missing_data  = "notBreaching"
  alarm_actions       = [var.alarm_topic_arn]
}
