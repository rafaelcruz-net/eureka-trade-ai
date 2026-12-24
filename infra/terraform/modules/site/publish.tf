# Role of the publication of the site (261221-site-comercial U5, SD-3): assumed through OIDC, without a long-lived key, only
# by a job of this repository in the GitHub Environment. It puts files in the bucket of the site and invalidates its
# cache; it reads the headers policy and never changes it, so only the founder changes the CSP. It deletes nothing: the
# files of the publication before stay for the rollback and for pages already open. The deploy role of the app
# (modules/delivery) does not change.

resource "aws_iam_role" "publish" {
  name                 = "${var.name}-site-publish"
  description          = "Publication of the commercial site by the GitHub workflow site-publish.yml (OIDC, no long-lived key)"
  max_session_duration = 3600
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Sid       = "OnlyAJobOfThisRepositoryInThisGitHubEnvironment"
      Effect    = "Allow"
      Principal = { Federated = var.github_oidc_provider_arn }
      Action    = "sts:AssumeRoleWithWebIdentity"
      Condition = {
        StringEquals = {
          "token.actions.githubusercontent.com:aud" = "sts.amazonaws.com"
          "token.actions.githubusercontent.com:sub" = "repo:${var.github_repository}:environment:${var.environment}"
        }
      }
    }]
  })
}

resource "aws_iam_role_policy" "publish" {
  name = "publish-the-site"
  role = aws_iam_role.publish.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid      = "ListTheBucketOfTheSite"
        Effect   = "Allow"
        Action   = ["s3:ListBucket"]
        Resource = [aws_s3_bucket.site.arn]
      },
      {
        Sid      = "ReadAndWriteTheFilesOfTheSite"
        Effect   = "Allow"
        Action   = ["s3:GetObject", "s3:PutObject"]
        Resource = ["${aws_s3_bucket.site.arn}/*"]
      },
      {
        Sid      = "InvalidateTheCacheOfTheSite"
        Effect   = "Allow"
        Action   = ["cloudfront:CreateInvalidation", "cloudfront:GetInvalidation"]
        Resource = [aws_cloudfront_distribution.site.arn]
      },
      {
        Sid      = "ReadTheHeadersOfTheSite"
        Effect   = "Allow"
        Action   = ["cloudfront:GetResponseHeadersPolicy"]
        Resource = ["arn:aws:cloudfront::${var.account_id}:response-headers-policy/${aws_cloudfront_response_headers_policy.site.id}"]
      },
      {
        # Holds even if another policy is attached to this role by mistake.
        Sid      = "NeverTheAppNorTheKeysNorTheSecrets"
        Effect   = "Deny"
        Action   = ["kms:*", "secretsmanager:*", "iam:*", "ecs:*", "ecr:*", "sts:AssumeRole"]
        Resource = ["*"]
      },
    ]
  })
}

output "publish_role_arn" {
  value = aws_iam_role.publish.arn
}
