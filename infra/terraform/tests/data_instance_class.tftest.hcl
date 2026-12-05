# 261201-bot-delete-discovery U4 (infrastructure-specification.md "Dimensionamento" and "Mudanças de configuração"): the
# app database is a db.t4g.small (about 200 connections by default, for the peak of 118 to 130 of the rolling update)
# and the TxSigner database keeps the db.t4g.micro. mock_provider: no AWS credential, no account, no network call. Run
# from infra/terraform: terraform init -backend=false && terraform test

mock_provider "aws" {
  mock_data "aws_iam_policy_document" {
    defaults = { json = "{\"Version\":\"2012-10-17\",\"Statement\":[]}" }
  }
  mock_resource "aws_db_instance" {
    defaults = { master_user_secret = [{ secret_arn = "arn:aws:secretsmanager:sa-east-1:111111111111:secret:rds-master-AbCdEf", kms_key_id = "k", secret_status = "active" }] }
  }
}

variables {
  name   = "eureka-real"
  vpc_id = "vpc-1"
  zone   = "sa-east-1a"
  subnet_ids = {
    app      = ["subnet-a", "subnet-d"]
    txsigner = ["subnet-t", "subnet-d"]
  }
  app_security_group_id      = "sg-a"
  txsigner_security_group_id = "sg-t"
}

run "app_database_is_a_small_instance" {
  command = plan

  module {
    source = "./modules/data"
  }

  assert {
    condition     = aws_db_instance.main["app"].instance_class == "db.t4g.small"
    error_message = "the app database is a db.t4g.small"
  }
  assert {
    condition     = aws_db_instance.main["txsigner"].instance_class == "db.t4g.micro"
    error_message = "the TxSigner database stays a db.t4g.micro"
  }
}
