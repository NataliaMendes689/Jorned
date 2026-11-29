output "alb_dns_name" {
  description = "DNS publico do Application Load Balancer"
  value       = module.compute.alb_dns_name
}

output "rds_endpoint" {
  description = "Endpoint privado do RDS MySQL"
  value       = module.database.db_endpoint
}

output "rds_secret_arn" {
  description = "ARN do segredo gerenciado no Secrets Manager para o RDS"
  value       = module.database.master_user_secret_arn
}

output "vpc_id" {
  description = "ID da VPC criada"
  value       = module.network.vpc_id
}
