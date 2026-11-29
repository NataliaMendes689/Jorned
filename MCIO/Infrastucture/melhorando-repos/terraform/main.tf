module "network" {
  source = "./modules/network"

  name_prefix          = "${var.project_name}-${var.environment}"
  vpc_cidr             = var.vpc_cidr
  availability_zones   = var.availability_zones
  public_subnet_cidrs  = var.public_subnet_cidrs
  private_subnet_cidrs = var.private_subnet_cidrs
}

module "database" {
  source = "./modules/database"

  name_prefix          = "${var.project_name}-${var.environment}"
  private_subnet_ids   = module.network.private_subnet_ids
  db_security_group_id = module.network.db_security_group_id
  db_instance_class    = var.db_instance_class
  db_name              = var.db_name
  db_username          = var.db_username
  multi_az             = var.multi_az
  skip_final_snapshot  = var.skip_final_snapshot
}

module "compute" {
  source = "./modules/compute"

  name_prefix           = "${var.project_name}-${var.environment}"
  vpc_id                = module.network.vpc_id
  public_subnet_ids     = module.network.public_subnet_ids
  private_subnet_ids    = module.network.private_subnet_ids
  alb_security_group_id = module.network.alb_security_group_id
  app_security_group_id = module.network.app_security_group_id
  instance_type         = var.instance_type
  db_endpoint           = module.database.db_endpoint
  db_name               = var.db_name
  db_secret_arn         = module.database.master_user_secret_arn
}
