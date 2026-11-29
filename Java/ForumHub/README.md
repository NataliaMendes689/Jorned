# ForumHub — API REST Segura com Spring Security, JWT, OAuth2 e 2FA

![ForumHub API](../../docs/capas/04-forumhub-spring-security.png)

API REST em **Java 21** e **Spring Boot 3.3.4** para gerenciamento de fórum, autenticação e autorização com Spring Security.

## Principais funcionalidades

- **Autenticação e controle de acesso:** perfis/papéis de usuário (RBAC) e tokens JWT stateless.
- **Login social OAuth2:** integração com **GitHub** e **Google**.
- **Autenticação em dois fatores (2FA):** suporte a código TOTP em aplicativos autenticadores e OTP por e-mail.
- **Validação e documentação:** Bean Validation com Spring Validation, persistência Spring Data JPA/MySQL e documentação OpenAPI/Swagger.

## Como executar

Configure as variáveis de ambiente de banco de dados, e-mail e credenciais OAuth2 em [`src/main/resources/application.properties`](src/main/resources/application.properties) e execute:

```powershell
mvn spring-boot:run
```
