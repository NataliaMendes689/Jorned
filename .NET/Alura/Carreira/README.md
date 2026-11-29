# CursosOnline.Api

![CursosOnline API](../../../docs/capas/05-cursosonline-dotnet.png)

API REST para gerenciamento de uma plataforma de cursos online: cursos, estudantes e matrículas, com autenticação por JWT e controle de acesso por papéis.

Projeto do desafio prático de backend .NET (Alura).

## Objetivo

Expor uma API documentada que permita:

- registrar e autenticar usuários, emitindo token JWT;
- controlar o acesso por papéis (`Admin`, `Instructor`, `Student`);
- CRUD de cursos, com listagem pública paginada e filtrada;
- CRUD de estudantes, vinculados a um usuário;
- matrícula de estudante em curso, sem duplicidade;
- erros padronizados e documentação Swagger com esquema Bearer.

## Requisitos

- [SDK .NET 8](https://dotnet.microsoft.com/download/dotnet/8.0) ou superior (o projeto tem como alvo `net8.0`)
- Certificado de desenvolvimento HTTPS confiável:

```bash
dotnet dev-certs https --trust
```

## Como rodar localmente

Todos os comandos abaixo rodam na raiz do repositório.

```bash
git clone <url-do-repositorio>
cd Carreira
dotnet tool restore
dotnet restore
```

Configure os segredos (seção seguinte) e depois:

```bash
dotnet run --project src/CursosOnline.Api
```

A aplicação sobe nos endereços fixos definidos em `Properties/launchSettings.json`:

| Protocolo | Endereço |
| --- | --- |
| HTTPS | https://localhost:7001 |
| HTTP | http://localhost:5001 |

O Swagger abre em https://localhost:7001/swagger.

Para escolher o perfil explicitamente:

```bash
dotnet run --project src/CursosOnline.Api --launch-profile https
```

## Configuração e segredos

Nenhum segredo fica no repositório. Em desenvolvimento, os valores sensíveis ficam no **user-secrets** da máquina; em outros ambientes, em **variáveis de ambiente**.

| Chave | Onde fica | Para que serve |
| --- | --- | --- |
| `ConnectionStrings:Default` | `appsettings.Development.json` em dev, variável de ambiente fora dele | banco da aplicação |
| `Jwt:Key` | user-secrets / variável de ambiente | chave de assinatura do token, mínimo de 32 bytes |
| `Jwt:Issuer`, `Jwt:Audience` | `appsettings.json` | emissor e audiência validados no token |
| `Jwt:ExpiresMinutes` | `appsettings.json` | validade do access token |
| `Jwt:RefreshExpiresDays` | `appsettings.json` | validade do refresh token |
| `Seed:AdminEmail` | `appsettings.Development.json` em dev, variável de ambiente fora dele | e-mail do admin criado no seed |
| `Seed:AdminPassword` | user-secrets / variável de ambiente | senha do admin criado no seed |
| `Cors:AllowedOrigins` | `appsettings.json` / variável de ambiente | origens liberadas no CORS; vazio bloqueia todas |

Configuração mínima para rodar em dev:

```bash
dotnet user-secrets set "Jwt:Key" "<chave-com-no-minimo-32-caracteres>" --project src/CursosOnline.Api
dotnet user-secrets set "Seed:AdminPassword" "<senha-forte>" --project src/CursosOnline.Api
dotnet user-secrets list --project src/CursosOnline.Api
```

A senha do admin passa pela mesma política do Identity (mínimo de 8 caracteres, com maiúscula, minúscula e dígito). Se não atender, o seed falha e a aplicação não sobe.

Equivalente por variável de ambiente, no PowerShell (o `__` separa os níveis do JSON):

```powershell
$env:Jwt__Key = "<chave-com-no-minimo-32-caracteres>"
$env:Seed__AdminPassword = "<senha-forte>"
$env:ConnectionStrings__Default = "Data Source=cursosonline.db"
```

Definido assim, o valor vale só para a sessão atual do terminal. Para persistir, use `setx` ou as variáveis de ambiente do sistema.

A aplicação não sobe sem `ConnectionStrings:Default`, `Jwt:Key`, `Jwt:Issuer` e `Jwt:Audience`: ela falha na inicialização dizendo qual chave está faltando. A chave do JWT também é checada no tamanho, porque o HS256 precisa de pelo menos 256 bits.

## Banco de dados e migrations

SQLite em desenvolvimento, pelo EF Core. O arquivo `cursosonline.db` é criado ao lado do projeto e está no `.gitignore`. Para usar SQL Server ou Postgres é preciso trocar o `UseSqlite` no `Program.cs`, a connection string e regerar as migrations — as atuais têm tipos e autoincremento do SQLite.

A ferramenta `dotnet-ef` está fixada no repositório (`.config/dotnet-tools.json`), então rode `dotnet tool restore` uma vez e depois:

```bash
dotnet ef migrations add NomeDaMigration --project src/CursosOnline.Api -o Data/Migrations
dotnet ef database update --project src/CursosOnline.Api
dotnet ef migrations list --project src/CursosOnline.Api
```

Em desenvolvimento a aplicação aplica as migrations pendentes sozinha na inicialização. Nos outros ambientes isso não acontece: o `dotnet ef database update` tem que ser parte do deploy, para o schema não mudar junto com o start da aplicação.

### Seed

Na inicialização a aplicação roda um seed idempotente (`Data/DatabaseInitializer.cs`), que pode rodar quantas vezes quiser sem duplicar nada:

- cria os papéis `Admin`, `Instructor` e `Student` se ainda não existirem;
- cria o usuário admin com as credenciais de `Seed:AdminEmail` / `Seed:AdminPassword` e o coloca no papel `Admin`.

Se `Seed:AdminEmail` ou `Seed:AdminPassword` não estiverem configurados, o seed do admin é ignorado com um aviso no log e só os papéis são criados. O `Seed:AdminEmail` só está em `appsettings.Development.json`, então fora de dev ele também precisa ser definido.

## Autenticação

ASP.NET Core Identity com armazenamento no EF Core, e JWT Bearer para as requisições. Não há cookie de autenticação: o projeto usa `AddIdentityCore`, então a única forma de se autenticar é pelo token.

Políticas configuradas no `Program.cs`:

- senha com no mínimo 8 caracteres, exigindo maiúscula, minúscula e dígito; caractere especial não é obrigatório;
- e-mail único, garantido na validação do Identity e por índice único no banco;
- lockout depois de 5 tentativas erradas, bloqueando por 15 minutos, valendo também para usuários novos;
- token validado em emissor, audiência, validade, assinatura e algoritmo, com tolerância de 30 segundos de diferença de relógio.

## Testes

O projeto `tests/CursosOnline.Api.Tests` sobe a API inteira em memória com `WebApplicationFactory` e bate nos endpoints por HTTP, cada classe com o seu próprio banco SQLite temporário. Não precisa configurar nada: a fábrica injeta connection string, chave do JWT e credenciais do admin.

```bash
dotnet test
dotnet test --filter Matricula
```

São 17 testes cobrindo o que mais dói se quebrar: autorização por papel, acesso ao dado de outra pessoa, matrícula duplicada, rematrícula reaproveitando a linha, estudante desativado, e-mail repetido, curso com matrícula, paginação e validação de entrada.

## Swagger

Em desenvolvimento o Swagger UI abre em https://localhost:7001/swagger e o documento OpenAPI fica em `/swagger/v1/swagger.json`. Fora de desenvolvimento ele não é exposto.

Os endpoints estão agrupados por tag (`Auth`, `Courses`, `Students`, `Enrollments`). Cada um traz o resumo, o papel exigido, os códigos de status que devolve e o corpo de erro em `ProblemDetails`. Os corpos de requisição vêm com exemplo preenchido.

Para chamar uma rota protegida:

1. abra `POST /api/auth/login` e execute com as credenciais do admin do seed;
2. copie o valor de `accessToken` da resposta;
3. clique em **Authorize**, no topo da página, e cole **só o token**, sem escrever `Bearer` na frente — o esquema é HTTP Bearer e o Swagger já monta o cabeçalho;
4. confirme e execute qualquer rota: o cadeado fechado indica que o token está sendo enviado.

O token vale `Jwt:ExpiresMinutes` (60 por padrão). Quando expirar, use `POST /api/auth/refresh` com o `refreshToken` e repita o Authorize com o token novo.

Quem preferir rodar fora do navegador: `src/CursosOnline.Api/CursosOnline.Api.http` tem o roteiro completo, encadeado — o login guarda o token e as chamadas seguintes já o reaproveitam. Funciona no Visual Studio e na extensão REST Client do VS Code.

## CORS

A política lê `Cors:AllowedOrigins` da configuração e libera só o que estiver nessa lista. Em desenvolvimento vêm `https://localhost:7001` e `http://localhost:5173`; em `appsettings.json` a lista está vazia, então fora de dev nenhuma origem passa até ser declarada por variável de ambiente.

## Endpoints

Todas as rotas ficam sob `/api`.

### Auth

| Método | Rota | Acesso | Respostas |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | público | 201 com id e e-mail, 400 se a senha não atender à política, 409 se o e-mail já existir |
| POST | `/api/auth/login` | público | 200 com `accessToken`, `expiresAt` e `refreshToken`, 401 em credencial inválida, 423 em conta bloqueada |
| POST | `/api/auth/refresh` | público, com refresh token válido | 200 com um novo par de tokens, 401 se estiver inválido, expirado ou já usado |

O registro cria o usuário no papel `Student`. O perfil de estudante é outro recurso, criado por um Admin em `/api/students`.

Claims do access token: `sub` com o id do usuário, `email`, `jti`, `exp` e um `role` por papel.

O refresh token é opaco, gerado com 32 bytes aleatórios, e no banco fica só o hash SHA-256 na tabela `RefreshTokens`. Cada uso gera um novo e revoga o anterior.

O login usa `CheckPasswordSignInAsync`, que conta as tentativas para o lockout. Como o Identity aqui não tem esquema de cookie, `PasswordSignInAsync` e `SignInAsync` não funcionam: eles tentam assinar no esquema `Identity.Application`, que não existe nesta configuração.

### Courses

| Método | Rota | Acesso | Respostas |
| --- | --- | --- | --- |
| GET | `/api/courses` | anônimo | 200 com a página de cursos |
| GET | `/api/courses/{id}` | anônimo | 200, 404 |
| POST | `/api/courses` | `Admin` ou `Instructor` | 201 com o curso criado, 400, 401, 403 |
| PUT | `/api/courses/{id}` | `Admin` ou `Instructor` | 204, 400, 401, 403, 404 |
| DELETE | `/api/courses/{id}` | `Admin` | 204, 401, 403, 404, 409 se o curso já tiver matrícula |

Parâmetros de `GET /api/courses`:

| Parâmetro | Padrão | Observação |
| --- | --- | --- |
| `page` | 1 | valor menor que 1 vira 1 |
| `pageSize` | 10 | limitado a 50 |
| `category` | — | filtro exato |
| `search` | — | busca por parte do título |
| `sortBy` | `createdAt` | aceita `title` ou `createdAt` |
| `desc` | `false` | inverte a ordenação |

A resposta sai como `{ items, page, pageSize, totalItems, totalPages }`.

Curso com matrícula não pode ser apagado: a FK está em `Restrict` e a API devolve 409 em vez de deixar o banco estourar. Não existe soft delete em `Course`.

### Students

| Método | Rota | Acesso | Respostas |
| --- | --- | --- | --- |
| GET | `/api/students` | `Admin` | 200 com a página de estudantes, 401, 403 |
| GET | `/api/students/me` | autenticado | 200 com o perfil do próprio usuário, 401, 404 se ainda não tiver perfil |
| GET | `/api/students/{id}` | `Admin` ou o próprio estudante | 200, 401, 403, 404 |
| POST | `/api/students` | `Admin` | 201 com o perfil criado, 400, 404 se o `userId` não existir, 409 se o usuário já tiver perfil ou o e-mail estiver em uso |
| PUT | `/api/students/{id}` | `Admin` ou o próprio estudante | 204, 400, 401, 403, 404, 409 em e-mail repetido |
| DELETE | `/api/students/{id}` | `Admin` | 204 |

Parâmetros de `GET /api/students`: `page`, `pageSize`, `search` (nome ou e-mail) e `isActive`.

O perfil é criado pelo Admin, informando o `userId` devolvido pelo registro. A checagem de "sou eu mesmo" compara o `UserId` do estudante com o `sub` do token, e está em um único lugar (`CanAccess`), para nenhuma rota esquecer dela.

`DELETE` é **soft delete**: marca `IsActive = false` e mantém a linha, porque o histórico de matrículas precisa continuar existindo. Estudante inativo não pode se matricular.

### Enrollments

| Método | Rota | Acesso | Respostas |
| --- | --- | --- | --- |
| POST | `/api/enrollments` | autenticado | 201 em matrícula nova, 200 ao reativar uma cancelada, 400, 403, 404, 409 em duplicada, 422 se o estudante estiver inativo |
| GET | `/api/enrollments/{id}` | `Admin` ou o dono | 200, 401, 403, 404 |
| GET | `/api/students/{id}/enrollments` | `Admin` ou o próprio estudante | 200 com a página de matrículas, 401, 403, 404 |
| DELETE | `/api/enrollments/{id}` | `Admin` ou o dono | 204, 403, 404, 409 se já estiver cancelada |

Parâmetros de `GET /api/students/{id}/enrollments`: `page`, `pageSize` e `status` (`1` ativa, `2` cancelada).

Quem decide o estudante da matrícula é o token, não o payload. Um estudante não envia `studentId`: se mandar o de outra pessoa, leva 403. Só o Admin informa `studentId`, e sem ele recebe 400.

Cancelar é mudança de status, não exclusão. Rematricular no mesmo curso reaproveita a linha cancelada em vez de criar outra, e por isso devolve 200 no lugar de 201 — o índice único em `(StudentId, CourseId)` não permitiria a segunda linha de qualquer forma.

Além da checagem antes de inserir, o `SaveChanges` é protegido contra `DbUpdateException`: se duas requisições simultâneas passarem pela checagem, quem perder a corrida recebe 409 em vez de erro 500.

### Erros

Toda resposta de erro sai em `ProblemDetails`, inclusive 401, 403 e 404 de rota inexistente, que por padrão viriam sem corpo nenhum (`AddProblemDetails` + `UseStatusCodePages`).

Exceção não tratada vira 500 com corpo padronizado e `traceId`, registrada no log com a stack completa, mas sem vazar nada disso na resposta. Fica em `Middleware/ExceptionHandlingMiddleware.cs`, primeiro do pipeline.

Validação de entrada usa data annotations. Onde o valor é aparado antes de salvar, a regra de tamanho roda sobre o valor já aparado, via `IValidatableObject` — senão um título como `"  ab  "` passaria no `MinLength(3)` e viraria `"ab"` no banco.

Os erros saem em `ProblemDetails`:

| Status | Quando |
| --- | --- |
| 400 | entrada inválida, com o dicionário `errors` por campo |
| 401 | sem token ou token inválido |
| 403 | papel sem permissão, ou tentativa de acessar dado de outra pessoa |
| 404 | recurso inexistente |
| 409 | conflito de estado: e-mail repetido, matrícula duplicada, curso com matrícula |
| 422 | regra de negócio violada, como matricular estudante inativo |

## Estrutura

```
Carreira/
├── CursosOnline.sln
├── README.md
├── CHANGELOG.md
├── LICENSE
├── .gitignore
├── .config/dotnet-tools.json
├── .github/pull_request_template.md
├── docs/
│   └── modelagem.md
└── src/
    └── CursosOnline.Api/
        ├── CursosOnline.Api.csproj
        ├── Program.cs
        ├── CursosOnline.Api.http
        ├── appsettings.json
        ├── appsettings.Development.json
        ├── appsettings.example.json
        ├── Controllers/
        │   ├── AuthController.cs
        │   ├── CoursesController.cs
        │   ├── EnrollmentsController.cs
        │   └── StudentsController.cs
        ├── Data/
        │   ├── AppDbContext.cs
        │   ├── DatabaseInitializer.cs
        │   ├── UtcDateTimeConverter.cs
        │   └── Migrations/
        ├── Dtos/
        │   ├── Auth/
        │   ├── Courses/
        │   ├── Enrollments/
        │   ├── Students/
        │   ├── PagedQuery.cs
        │   └── PagedResult.cs
        ├── Middleware/
        │   └── ExceptionHandlingMiddleware.cs
        ├── Models/
        │   ├── ApplicationUser.cs
        │   ├── Course.cs
        │   ├── Enrollment.cs
        │   ├── EnrollmentStatus.cs
        │   ├── RefreshToken.cs
        │   └── Student.cs
        ├── Swagger/
        │   └── ExampleSchemaFilter.cs
        ├── Security/
        │   ├── ClaimsPrincipalExtensions.cs
        │   ├── JwtOptions.cs
        │   ├── Roles.cs
        │   └── TokenService.cs
        └── Properties/launchSettings.json
    └── ...
tests/
└── CursosOnline.Api.Tests/
    ├── ApiFactory.cs
    ├── ApiClient.cs
    ├── CoursesEndpointsTests.cs
    └── EnrollmentsEndpointsTests.cs
```

## Documentação

- [Modelagem de dados](docs/modelagem.md) — tabelas, colunas, índices e regras de negócio.

## Erros comuns

| Sintoma | Causa provável | Solução |
| --- | --- | --- |
| A aplicação não sobe e reclama de `Jwt:Key` | segredo não configurado nesta máquina | rode o `dotnet user-secrets set` da seção de segredos |
| `Jwt:Key precisa de no minimo 32 bytes` | chave curta demais para HS256 | gere uma chave maior, por exemplo com `openssl rand -base64 48` |
| O navegador avisa que o certificado não é confiável | certificado de desenvolvimento não instalado | `dotnet dev-certs https --trust` |
| 401 em toda rota protegida, mesmo logando | token colado no Swagger com a palavra `Bearer` na frente | cole só o token; o esquema já monta o cabeçalho |
| 401 depois de um tempo logado | access token expirou (60 minutos) | chame `POST /api/auth/refresh` e refaça o Authorize |
| `no such table` ao subir fora de desenvolvimento | migrations não aplicadas no deploy | rode `dotnet ef database update` antes de subir a aplicação |
| `dotnet ef` não encontrado | ferramenta local não restaurada | rode `dotnet tool restore` na raiz |
| O seed não cria o admin | falta `Seed:AdminEmail` ou `Seed:AdminPassword` | configure as duas chaves; o log avisa qual faltou |

## Licença e histórico

- [LICENSE](LICENSE) — MIT.
- [CHANGELOG.md](CHANGELOG.md) — o que entrou em cada versão.
- [appsettings.example.json](src/CursosOnline.Api/appsettings.example.json) — modelo da configuração, com valores fictícios. Nenhum segredo real é versionado.

## Convenções de trabalho

- **Branches:** `main` estável; cada entrega em `feature/<descricao-curta>`.
- **Commits:** [Conventional Commits](https://www.conventionalcommits.org/pt-br/v1.0.0/) — `feat:`, `fix:`, `docs:`, `chore:`, `refactor:`, `test:`.
- **Pull requests:** usam o template em `.github/pull_request_template.md`.

## Roadmap

- [x] Tarefa 1 — criar e configurar o projeto
- [x] Tarefa 2 — modelagem de dados
- [x] Tarefa 3 — banco de dados, EF Core e Identity
- [x] Tarefa 4 — endpoints de cursos e autenticação
- [x] Tarefa 5 — endpoints de estudantes
- [x] Tarefa 6 — endpoints de matrículas
- [x] Tarefa 7 — validações e erros padronizados
- [x] Tarefa 8 — documentação com Swagger
- [x] Tarefa 9 — repositório pronto para publicação
