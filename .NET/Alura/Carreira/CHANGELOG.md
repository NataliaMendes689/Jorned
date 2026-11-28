# Changelog

Formato baseado em [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/).

## [0.1.0] - 2026-11-04

Primeira versão completa da API.

### Adicionado

- Projeto ASP.NET Core Web API em .NET 8, com HTTPS e portas fixas (7001 e 5001).
- Modelagem de `Course`, `Student` e `Enrollment`, com `Enrollment` como tabela de junção explícita e documentação em `docs/modelagem.md`.
- EF Core com SQLite, ASP.NET Core Identity e JWT Bearer, com migrations e seed idempotente de papéis e usuário admin.
- Endpoints de autenticação: registro, login e refresh token rotativo, guardado como hash.
- CRUD de cursos com paginação, filtro por categoria, busca por título, ordenação e autorização por papel.
- Endpoints de estudantes, com acesso restrito ao Admin ou ao próprio estudante, e desativação por soft delete.
- Endpoints de matrícula, com bloqueio de duplicidade por índice único, reativação de matrícula cancelada e cancelamento que preserva o histórico.
- Erros padronizados em `ProblemDetails`, incluindo 401, 403, 404 de rota e 500.
- Documentação Swagger com esquema Bearer, exemplos e papéis por endpoint, e arquivo `.http` com o roteiro de chamadas.
- CORS restrito às origens declaradas em `Cors:AllowedOrigins`.

### Corrigido

- Estouro de `int` na paginação: `page` alto devolvia a primeira página como se fosse a última.
- Validação de tamanho mínimo rodando antes do `Trim`, que deixava passar título de 2 caracteres com espaços em volta.
- `DateTime` voltando do SQLite sem `Kind`, o que fazia data UTC ser serializada como horário local.
