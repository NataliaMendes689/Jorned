# CodeChella — API Reativa com Spring WebFlux, R2DBC e PostgreSQL

API REST e streaming reativo em **Java 21** e **Spring Boot WebFlux** desenvolvida a partir dos desafios da trilha *Java e Spring: construindo aplicações reativas com WebFlux* (`Eventos`, `Ingressos`, `Vendas`, `SSE` e tradução com DeepL).

## Stack & Arquitetura Reativa

- **Java 21** + **Spring Boot 3.3.5 (WebFlux / Netty)**
- **Project Reactor (`Mono`, `Flux`, `Sinks.Many`)** para programação assíncrona não bloqueante e **Server-Sent Events (SSE)**
- **Spring Data R2DBC** + **PostgreSQL 16** em runtime (`r2dbc-postgresql`)
- **Flyway** (`V001` a `V005`) para versionamento e carga inicial de `eventos`, `ingressos` e `vendas`
- **WebClient** para consumo reativo da API de tradução **DeepL**
- **Bean Validation** + respostas HTTP semânticas (`201`, `204`, `400`, `404`, `503`)
- **Testes automatizados reativos** com `WebTestClient`, `StepVerifier`, H2 R2DBC em memória e servidor Netty efêmero para validar tradução sem chave externa
- **Docker**, **Docker Compose** e **GitHub Actions CI**

## Funcionalidades Implementadas

1. **Eventos (`/eventos`)**
   - `GET /eventos` — lista todos os eventos de forma reativa
   - `GET /eventos/{id}` — busca evento por ID (`404` se inexistente)
   - `GET /eventos/categoria/{tipo}` — streaming **SSE** (`text/event-stream`) filtrando por categoria (`SHOW`, `CONCERTO`, `TEATRO`, `PALESTRA`, `WORKSHOP`) e emitindo novos cadastros em tempo real via `Sinks.Many`
   - `GET /eventos/{id}/traduzir/{idioma}` — traduz a descrição do evento de forma não bloqueante via DeepL `WebClient`
   - `POST /eventos` — cadastra novo evento (`201 Created`) e publica no fluxo SSE
   - `PUT /eventos/{id}` — altera um evento de forma assíncrona
   - `DELETE /eventos/{id}` — exclui um evento (`204 No Content`)

2. **Ingressos & Controle de Vendas (`/ingressos`)**
   - `GET /ingressos`, `GET /ingressos/{id}`, `GET /ingressos/evento/{eventoId}`
   - `GET /ingressos/{id}/disponivel` — streaming **SSE** (`text/event-stream`) acompanhando a disponibilidade em tempo real após cada venda
   - `POST /ingressos` (`201 Created`), `PUT /ingressos/{id}`, `DELETE /ingressos/{id}` (`204 No Content`)
   - `POST /ingressos/compra` — operação transacional (`@Transactional`) que valida disponibilidade em estoque, registra a venda na tabela `vendas`, decrementa `ingressos.total` e notifica assinantes SSE

## Como Executar

### 1. Testes e empacotamento local (sem necessidade de PostgreSQL ou chave DeepL)

```bash
mvn -B clean test package
```

Os testes usam `r2dbc-h2` em memória com as mesmas migrations Flyway (`V001`–`V005`) e um servidor HTTP Netty local efêmero para simular a resposta da API DeepL.

### 2. Execução com Docker Compose (API + PostgreSQL 16)

```bash
export DEEPL_APIKEY=sua-chave-deepl   # opcional; necessário apenas para /traduzir/{idioma}
docker compose up --build
```

### 3. Execução local com PostgreSQL existente

Configure as variáveis de ambiente (ou use os defaults `postgres/postgres` no banco `codechella`):

```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=codechella
export DB_USER=postgres
export DB_PASSWORD=postgres
export DEEPL_APIKEY=sua-chave-deepl

mvn spring-boot:run
```

---

## Texto pronto para Vitrine / EmpregaONE

- **Título:** CodeChella — API Reativa com Spring WebFlux, R2DBC e SSE
- **Tecnologias (ordem alfabética):** `API Rest`, `Docker`, `Flyway`, `Java`, `JUnit`, `PostgreSQL`, `Project Reactor`, `R2DBC`, `Spring Boot`, `Spring WebFlux`, `SSE`, `WebClient`
- **Descrição:** API reativa não bloqueante em Java 21 e Spring WebFlux sobre Netty, com persistência assíncrona via Spring Data R2DBC e PostgreSQL versionado por Flyway. Implementa CRUD de eventos e ingressos, controle transacional de estoque e vendas, streaming em tempo real via Server-Sent Events (SSE) com `Sinks.Many`, tradução reativa de descrições via WebClient (DeepL) e suíte completa de testes com `WebTestClient` e `StepVerifier`.
