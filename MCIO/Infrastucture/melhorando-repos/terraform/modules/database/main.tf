resource "aws_db_subnet_group" "this" {
  name       = "${var.name_prefix}-db-subnets"
  subnet_ids = var.private_subnet_ids

  tags = {
    Name = "${var.name_prefix}-db-subnets"
  }
}

resource "aws_db_instance" "this" {
  identifier                  = "${var.name_prefix}-mysql"
  engine                      = "mysql"
  engine_version              = "8.0"
  instance_class              = var.db_instance_class
  allocated_storage           = var.allocated_storage
  storage_type                = "gp3"
  storage_encrypted           = true
  db_name                     = var.db_name
  username                    = var.db_username
  manage_master_user_password = true
  db_subnet_group_name        = aws_db_subnet_group.this.name
  vpc_security_group_ids      = [var.db_security_group_id]
  publicly_accessible         = false
  multi_az                    = var.multi_az
  backup_retention_period     = 7
  skip_final_snapshot         = var.skip_final_snapshot
  deletion_protection         = !var.skip_final_snapshot

  tags = {
    Name = "${var.name_prefix}-mysql"
  }
}
