# MCIO — Infraestrutura AWS WordPress Modular & Observabilidade (`melhorando-repos`)

Evolução da documentação conceitual original de [`MCIO/Infrastucture/ReadMe`](../ReadMe/README) para código executável **Terraform >= 1.6 (AWS Provider `~> 5.0`)**, stack local de observabilidade (**Prometheus + Alertas + Grafana**) e suíte automatizada **Policy-as-Code**.

## Arquitetura implementada

```mermaid
flowchart LR
    User["HTTPS / HTTP"] --> ALB["ALB (Subnets Publicas)"]
    ALB --> ASG["ASG Amazon Linux 2023 + Apache/PHP (Subnets Privadas, IMDSv2 + SSM)"]
    ASG --> RDS["RDS MySQL 8.0 Multi-AZ (Subnets Privadas, Criptografado + Secrets Manager)"]
    PROM["Prometheus :9090 + Grafana :3000"] --> ASG
```

## Controles de segurança (Menor Privilégio)

- **Zero SSH (`22`) exposto:** acesso administrativo substituído por **AWS Systems Manager (SSM)** via IAM Role (`AmazonSSMManagedInstanceCore`).
- **RDS privado e criptografado:** `publicly_accessible = false`, `storage_encrypted = true`, acessível somente pela porta `3306` a partir do Security Group da aplicação.
- **Zero senhas no código:** credenciais administradas pelo **AWS Secrets Manager** (`manage_master_user_password = true`).
- **Instâncias blindadas:** `IMDSv2` obrigatório (`http_tokens = "required"`), volumes EBS criptografados e validação de variáveis (`validation`).

## Como validar

```powershell
# Policy-as-code (Python stdlib)
python -m unittest discover -s tests -v

# Formatação e validação Terraform
terraform -chdir=terraform fmt -check -recursive
terraform -chdir=terraform init -backend=false
terraform -chdir=terraform validate
```
