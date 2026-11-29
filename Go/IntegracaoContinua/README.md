# API de Alunos em Go (Gin + GORM + PostgreSQL + Integração Contínua)

![Go Alunos API](../../docs/capas/07-go-alunos-ci.png)

API REST e páginas HTML construídas em **Go 1.22** com **Gin** e **GORM/PostgreSQL**, evoluída a partir da base `3983-integracao-continua-main` com correções de status HTTP, tratamento de erros, `healthcheck`, `Dockerfile` multi-stage e pipeline CI completo.

## Principais melhorias aplicadas

- **Conexão e Healthcheck (`database/db.go`, `GET /health`):** valores padrão configuráveis via variáveis de ambiente (`DB_HOST`, `DB_USER`, `DB_PASSWORD`, `DB_NAME`, `DB_PORT`) e verificação real de conectividade com `database.Ping()`.
- **Correções de semântica HTTP (`controllers/controller.go`):**
  - `POST /alunos` retorna `201 Created` e trata falhas de persistência.
  - `PATCH /alunos/:id` retorna `404 Not Found` caso o ID não exista (evitando criação acidental via `Save`).
  - `DELETE /alunos/:id` verifica `RowsAffected` e retorna `404 Not Found` para registros inexistentes.
- **Rotas limpas (`routes/route.go`):** separação de `SetupRouter()` e remoção de rota duplicada quebrada `/alunos/`.
- **Testes automatizados (`main_test.go`):** substituição de `io/ioutil`, limpeza determinística com `Unscoped().Delete(...)` e cobertura de cenários de sucesso, validação (`400`) e não encontrado (`404`) em todos os endpoints.
- **Containerização e CI:** [`Dockerfile`](Dockerfile) multi-stage (`golang:1.22-alpine` -> `alpine:3.20`) com usuário não-root, [`docker-compose.yml`](docker-compose.yml) com `healthcheck` no PostgreSQL, e workflow [`.github/workflows/go-integracao-continua-ci.yml`](../../.github/workflows/go-integracao-continua-ci.yml) usando PostgreSQL service container (corrigindo secrets ausentes do workflow original).

## Como executar e testar

```powershell
# Subir PostgreSQL e aplicação
docker compose up --build

# Executar vet e testes com PostgreSQL em execução
go vet ./...
go test -v ./...
```
