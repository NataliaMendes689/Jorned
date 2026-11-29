output "db_endpoint" {
  value = aws_db_instance.this.endpoint
}

output "master_user_secret_arn" {
  value = try(aws_db_instance.this.master_user_secret[0].secret_arn, null)
}
