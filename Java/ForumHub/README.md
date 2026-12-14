# ForumHub — API REST Segura com Spring Security, JWT, OAuth2 e 2FA

![ForumHub API](../../docs/capas/04-forumhub-spring-security.png)

API REST em **Java 21** e **Spring Boot 3.3.4** para gerenciamento de fórum, autenticação e autorização com Spring Security.

## Principais funcionalidades

- **Autenticação e controle de acesso:** perfis/papéis de usuário (RBAC) e tokens JWT stateless.
- **Login social OAuth2:** integração com **GitHub** e **Google**.
- **Autenticação em dois fatores (2FA):** suporte a código TOTP em aplicativos autenticadores e OTP por e-mail.
- **Validação e documentação:** Bean Validation com Spring Validation, persistência Spring Data JPA/MySQL e documentação OpenAPI/Swagger.

## Endpoints

| Área | Método e rota |
|---|---|
| Autenticação | `POST /login`, `POST /verificar-a2f`, `POST /atualizar-token` |
| Login social | `GET /login/github`, `GET /login/github/autorizado`, `GET /login/google`, `GET /login/google/autorizado` |
| Usuários | `POST /registrar`, `GET /verificar-conta`, `GET /{nomeUsuario}`, `PUT /editar-perfil`, `PATCH /alterar-senha`, `DELETE /desativar`, `PATCH /reativar-conta/{id}`, `PATCH /adicionar-perfil/{id}` |
| 2FA | `PATCH /configurar-a2f`, `PATCH /ativar-a2f` |
| Cursos | `GET /cursos` |
| Tópicos | `POST /topicos`, `GET /topicos`, `GET /topicos/{id}`, `PUT /topicos`, `PATCH /topicos/{id}`, `DELETE /topicos/{id}` |
| Respostas | `POST /topicos/{idTopico}/respostas`, `PUT /topicos/{idTopico}/respostas`, `PATCH /topicos/{idTopico}/respostas/{id}`, `DELETE /topicos/{idTopico}/respostas/{id}` |

## Configuração

O banco é MySQL em `localhost` (o schema `forum_hub` é criado na primeira execução e as tabelas vêm das migrations Flyway).

| Variável | Uso |
|---|---|
| `EMAIL_USERNAME`, `EMAIL_PASSWORD` | Envio dos e-mails de verificação e OTP (SMTP do Gmail) |
| `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET` | Login com GitHub |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Login com Google |
| `JWT_SECRET` | Chave de assinatura dos tokens JWT |

## Como executar

```powershell
mvn spring-boot:run
```
