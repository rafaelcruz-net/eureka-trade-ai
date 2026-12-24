# Certificate and addresses of the site (261221-site-comercial U5). CloudFront only takes a certificate of us-east-1: the
# root refuses the site in any other region. Every other record of the zone (app, api, admin, e-mail) is not managed here.

locals {
  # Fixed keys: the plan knows them before the certificate exists.
  hosts = { root = var.domain, www = "www.${var.domain}" }

  addresses = var.dns_enabled ? {
    for pair in setproduct(keys(local.hosts), ["A", "AAAA"]) :
    "${pair[0]}-${pair[1]}" => { name = local.hosts[pair[0]], type = pair[1] }
  } : {}
}

resource "aws_acm_certificate" "site" {
  domain_name               = var.domain
  subject_alternative_names = [local.hosts.www]
  validation_method         = "DNS"
  lifecycle {
    create_before_destroy = true
  }
}

resource "aws_route53_record" "validation" {
  for_each = local.hosts

  zone_id         = var.hosted_zone_id
  name            = one([for option in aws_acm_certificate.site.domain_validation_options : option.resource_record_name if option.domain_name == each.value])
  type            = one([for option in aws_acm_certificate.site.domain_validation_options : option.resource_record_type if option.domain_name == each.value])
  records         = [one([for option in aws_acm_certificate.site.domain_validation_options : option.resource_record_value if option.domain_name == each.value])]
  ttl             = 300
  allow_overwrite = true
}

resource "aws_acm_certificate_validation" "site" {
  certificate_arn         = aws_acm_certificate.site.arn
  validation_record_fqdns = [for record in aws_route53_record.validation : record.fqdn]
}

resource "aws_route53_record" "address" {
  for_each = local.addresses

  zone_id = var.hosted_zone_id
  name    = each.value.name
  type    = each.value.type
  alias {
    name                   = aws_cloudfront_distribution.site.domain_name
    zone_id                = aws_cloudfront_distribution.site.hosted_zone_id
    evaluate_target_health = false
  }
}
