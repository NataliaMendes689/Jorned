variable "aws_region" {
  description = "Regiao AWS de implantacao"
  type        = string
  default     = "us-east-1"
}

variable "project_name" {
  description = "Nome base para identificacao dos recursos"
  type        = string
  default     = "mcio-wordpress"

  validation {
    condition     = can(regex("^[a-z0-9-]+$", var.project_name))
    error_message = "project_name deve conter apenas letras minusculas, numeros e hifens."
  }
}

variable "environment" {
  description = "Ambiente alvo (dev, staging, prod)"
  type        = string
  default     = "prod"

  validation {
    condition     = contains(["dev", "staging", "prod"], var.environment)
    error_message = "environment deve ser dev, staging ou prod."
  }
}

variable "vpc_cidr" {
  description = "Bloco CIDR da VPC"
  type        = string
  default     = "10.20.0.0/16"
}

variable "availability_zones" {
  description = "Duas zonas de disponibilidade para alta disponibilidade"
  type        = list(string)
  default     = ["us-east-1a", "us-east-1b"]

  validation {
    condition     = length(var.availability_zones) == 2
    error_message = "Informe exatamente 2 zonas de disponibilidade."
  }
}

variable "public_subnet_cidrs" {
  description = "CIDRs das subnets publicas (ALB e NAT)"
  type        = list(string)
  default     = ["10.20.1.0/24", "10.20.2.0/24"]
}

variable "private_subnet_cidrs" {
  description = "CIDRs das subnets privadas (EC2 ASG e RDS)"
  type        = list(string)
  default     = ["10.20.11.0/24", "10.20.12.0/24"]
}

variable "instance_type" {
  description = "Tipo da instancia EC2 no Auto Scaling Group"
  type        = string
  default     = "t3.micro"
}

variable "db_instance_class" {
  description = "Classe da instancia RDS MySQL"
  type        = string
  default     = "db.t3.micro"
}

variable "db_name" {
  description = "Nome inicial do schema MySQL do WordPress"
  type        = string
  default     = "wordpress"
}

variable "db_username" {
  description = "Usuario administrador do RDS MySQL"
  type        = string
  default     = "wp_admin"
}

variable "multi_az" {
  description = "Habilita replicacao Multi-AZ no RDS"
  type        = bool
  default     = true
}

variable "skip_final_snapshot" {
  description = "Pular snapshot final ao destruir (usar true apenas em dev)"
  type        = bool
  default     = false
}
