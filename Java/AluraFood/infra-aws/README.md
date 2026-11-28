# AluraFood — Infraestrutura AWS com AWS CDK (Java)

Infraestrutura como Código (IaC) em **AWS CDK v2 (Java 21)** para o deploy do microsserviço `pedidos-ms` do **AluraFood** em **Amazon ECS Fargate + RDS MySQL + Amazon ECR**, evoluída a partir da base `aula05` para práticas de arquitetura **AWS Well-Architected**.

## Arquitetura

```mermaid
flowchart LR
    User(["Cliente / Internet"]) --> ALB["Application Load Balancer (Public Subnets)"]
    subgraph VPC["AluraFood VPC (3 Tiers + S3 Gateway Endpoint + Flow Logs)"]
        ALB --> ECS["ECS Fargate: pedidos-ms (Private Subnets, No Public IP)"]
        ECS -->|TCP 3306 via SG-to-SG| RDS[("RDS MySQL 8.0 (Isolated Subnets, GP3 Encrypted)")]
        ECS -->|Credenciais em tempo de execução| SM["AWS Secrets Manager"]
        ECS -->|Pull de imagem| ECR["Amazon ECR (Scan on Push + Lifecycle)"]
    end
    ECS -->|Logs e Métricas| CW["CloudWatch Logs, Container Insights & Alarms"]
    CW -->|Alertas| SNS["SNS Topic"]
```

## Principais melhorias sobre a base `aula05`

- **Segurança de banco e segredos:** remoção de `CfnParameter senha`, `SecretValue.unsafePlainText`, output de senha em texto claro e regra `Peer.anyIpv4()` na porta `3306`; credenciais agora são geradas automaticamente no **AWS Secrets Manager** e injetadas via `secrets` na Task Definition, com regra `CfnSecurityGroupIngress` restrita exclusivamente ao Security Group do serviço ECS.
- **Isolamento de rede em 3 camadas:** sub-redes `Public` (ALB/NAT), `Application` (`PRIVATE_WITH_EGRESS` para tarefas Fargate com `assignPublicIp=false`) e `Database` (`PRIVATE_ISOLATED` e `publiclyAccessible=false` para o RDS), além de **S3 Gateway Endpoint** e **VPC Flow Logs**.
- **Repositório ECR gerenciado (`AluraEcrStack`):** criação do repositório via CDK com `imageScanOnPush=true`, criptografia `AES_256` e políticas de ciclo de vida (expiração de imagens sem tag após 7 dias e retenção máxima configurável).
- **Resiliência e disponibilidade no ECS/ALB:** `DeploymentCircuitBreaker` com rollback automático, health check configurado em `GET /pedidos/porta`, `enableExecuteCommand=true`, e Auto Scaling por **CPU (70%)**, **Memória (65%)** e **requisições por target (1000)**.
- **Observabilidade e FinOps:** `Container Insights` habilitado no cluster, exportação de logs `error` e `slowquery` do RDS, retenção configurável em todos os `LogGroup`s, 4 alarmes no CloudWatch (CPU, Memória, ALB 5XX e Unhealthy Hosts) conectados a um tópico **SNS**, e tags globais (`Project`, `Environment`, `ManagedBy`, `Component`).
- **Parametrização por ambiente (`EnvConfig`):** suporte nativo a `-c env=dev` e `-c env=prod`.

## Configuração `dev` vs `prod`

| Recurso / Parâmetro | `dev` (padrão) | `prod` |
|---|---|---|
| AZs / NAT Gateways | `2` AZs / `1` NAT Gateway | `3` AZs / `3` NAT Gateways |
| RDS MySQL (`VER_8_0`) | `db.t3.micro`, Single-AZ, `20–50 GiB`, backup `1d` | `db.t3.small`, Multi-AZ, `50–200 GiB`, backup `7d` |
| Proteção contra exclusão RDS | Desabilitada (`DESTROY`) | Habilitada (`SNAPSHOT`) |
| Fargate Task (`cpu` / `memory`) | `512` / `1024 MiB`, `desired=1` (`1..3`) | `1024` / `2048 MiB`, `desired=2` (`2..6`) |
| ECR Mutabilidade / Retenção | `MUTABLE` / até `10` imagens | `IMMUTABLE` / até `25` imagens |
| Retenção de CloudWatch Logs | `7` dias | `30` dias |

## Verificação local (Java 21 + Maven + Node.js)

Os testes unitários usam `software.amazon.awscdk.assertions.Template` para validar os templates CloudFormation sintetizados para `dev` e `prod`:

```powershell
mvn -f pom.xml -B test
```

Para sintetizar todas as 5 stacks localmente via Maven:

```powershell
mvn -f pom.xml -B exec:java
```

## Comandos AWS CDK

```powershell
# Listar stacks (ambiente dev por padrão)
cdk ls

# Sintetizar CloudFormation para dev ou prod
cdk synth -c env=dev
cdk synth -c env=prod -c imageTag=1.0.0 -c alertEmail=alertas@exemplo.com

# Comparar e implantar todas as stacks
cdk diff --all -c env=dev
cdk deploy --all -c env=dev
```

## Build e envio da imagem Docker (`pedidos-ms`) para o ECR

```powershell
# Autenticar Docker no ECR (substitua <REGION> e <ACCOUNT_ID>)
aws ecr get-login-password --region <REGION> | docker login --username AWS --password-stdin <ACCOUNT_ID>.dkr.ecr.<REGION>.amazonaws.com

# Build multi-stage a partir de Java/AluraFood/pedidos
docker build -t <ACCOUNT_ID>.dkr.ecr.<REGION>.amazonaws.com/alurafood-pedidos-dev:latest ../pedidos
docker push <ACCOUNT_ID>.dkr.ecr.<REGION>.amazonaws.com/alurafood-pedidos-dev:latest
```
