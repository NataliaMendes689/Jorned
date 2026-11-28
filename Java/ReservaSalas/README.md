# Reserva de Salas

API REST em Java 21 e Spring Boot para cadastrar salas e usuários e administrar reservas.

## Requisitos

- Java 21
- Maven 3.9+
- Docker Desktop (opcional, para executar com PostgreSQL)

## Executar localmente

```powershell
mvn spring-boot:run
```

O perfil `dev` usa H2 em memória. O console do H2 fica disponível em
`http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:reservas`, usuário `sa`, senha vazia).

## Executar com Docker

```powershell
docker compose up --build
```

O Compose inicia PostgreSQL e API. Credenciais locais podem ser substituídas pelas variáveis
`POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` e `SERVER_PORT`. Não use os valores de
desenvolvimento em produção.

## API v1

Todos os recursos ficam sob `/api/v1`:

| Recurso | Rotas |
| --- | --- |
| Salas | `GET/POST /salas`, `GET/PUT/DELETE /salas/{id}` |
| Usuários | `GET/POST /usuarios`, `GET/PUT/DELETE /usuarios/{id}` |
| Reservas | `GET/POST /reservas`, `GET/PUT /reservas/{id}`, `POST /reservas/{id}/cancelamento` |

As listagens aceitam `page` e `size`. A criação de reserva recebe IDs de sala e usuário e
horários ISO-8601 locais, por exemplo `2026-11-27T09:00:00`. Reservas usam intervalos
semiabertos: `[início, fim)`, portanto uma reserva pode começar exatamente quando a anterior
termina. Somente reservas `ATIVA` participam da verificação de conflito. Cancelamento só
permite a transição `ATIVA` -> `CANCELADA`.

Erros de validação retornam HTTP 400, recursos inexistentes HTTP 404 e conflitos de regra ou
integridade HTTP 409. As respostas contêm status, mensagem e campo quando aplicável.

## Verificação

```powershell
mvn test
mvn package
```
