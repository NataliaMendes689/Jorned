output "alb_dns_name" {
  value = aws_lb.wordpress.dns_name
}

output "asg_name" {
  value = aws_autoscaling_group.wordpress.name
}
