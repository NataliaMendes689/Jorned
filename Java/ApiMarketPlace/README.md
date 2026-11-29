# ApiMarketPlace — Arquitetura Hexagonal, Mappers (MapStruct) e Testes em Java

![ApiMarketPlace](../../docs/capas/06-apimarketplace-hexagonal.png)

API multi-módulo em **Java 21** e **Spring Boot 3.4.6** para cadastro e consulta de produtos no marketplace, estruturada em **Arquitetura Limpa / Hexagonal** com foco em testes unitários, de mapeamento, de camada web/persistência e de integração.

## Estrutura de Módulos

- [`domain`](domain/) — **Domínio e Casos de Uso** (`Produto`, `Foto`, portas de repositório e casos de uso `CadastroProdutoUseCase` e `ConsultaProdutoUseCase`), factories (`ProdutoFactory`, `FotoFactory`) e asserções centralizadas (`ProdutoAssertions`, `FotoAssertions` com `AssertJ` + validação de cobertura via reflexão).
- [`infra`](infra/) — **Infraestrutura e Adaptadores** (JPA/PostgreSQL/Flyway, OpenAPI PetStore com `openapi-generator-maven-plugin`, AWS S3, RabbitMQ, Redis e mappers MapStruct `PetDtoMapper` e `ProdutoMsgMapper`), além de testes `@DataJpaTest` e testes de mapper com `ProdutoMsgAssertions` / `FotoMsgAssertions`.
- [`application`](application/) — **API REST v1** (`ProdutoController`, `ExceptionAdvice`, DTOs com Bean Validation, mapper `ProdutoDtoMapper` e cache Redis), além de testes de controller (`MockMvc`) e de mapper (`ProdutoDtoMapperTest`).
- [`iandt`](iandt/) — **Testes de Integração End-to-End** (`@SpringBootTest`, REST Assured, WireMock e Testcontainers para PostgreSQL, LocalStack S3, RabbitMQ e Redis).

## Práticas de Testes e Mappers aplicadas

- **JUnit 5 (`@Nested`, `@ParameterizedTest`, `@BeforeEach`, `@AfterEach`):** organização hierárquica por operação (`Cadastrar` / `Consultar` / `Converter` -> `Sucesso` / `Erro`), limpeza explícita de estado e mocks entre execuções.
- **AssertJ + Assertions centralizadas:** classes `*Assertions` garantem legibilidade e verificam por reflexão que todos os getters dos DTOs e entidades mapeados foram validados.
- **Factories isoladas por camada:** geração consistente de objetos de domínio e DTOs evitando acoplamento de DTOs nos testes de caso de uso.
- **MapStruct:** conversão explícita entre `ProdutoDto.Request`/`Response`, `PetDto` e `ProdutoMsg`/`FotoMsg` sem código boilerplate.

## Como verificar

```powershell
# Compilar todos os módulos, gerar mappers/OpenAPI e executar testes unitários, de mapper, JPA e MockMvc
mvn -B clean verify

# Executar os testes de integração completos (requer Docker ativo para Testcontainers)
mvn -B test -DintegrationTests=true

# Subir toda a stack com Docker Compose (PostgreSQL, LocalStack S3, RabbitMQ, Redis e API)
mvn -B package -DskipTests
docker compose up --build
```

## CI/CD (GitHub Actions)

O workflow [`.github/workflows/api-marketplace-ci.yml`](../../.github/workflows/api-marketplace-ci.yml) executa os testes unitários e de containers (`Testcontainers`), empacota o `.jar` pulando testes redundantes (`-DskipTests`), publica o artefato do build e, na branch `main` (quando configurados `DOCKERHUB_USERNAME` e `DOCKERHUB_TOKEN`), faz o push da imagem baseada em `alpine/java:21-jdk`.
