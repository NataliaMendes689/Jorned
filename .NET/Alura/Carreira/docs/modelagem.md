# Modelagem de dados

Modelo do domínio da API de cursos online. O banco de desenvolvimento é SQLite, criado pelas migrations do EF Core.

## Visão geral

```mermaid
erDiagram
    AspNetUsers ||--o| Students : "perfil"
    Students ||--o{ Enrollments : "possui"
    Courses ||--o{ Enrollments : "recebe"

    AspNetUsers {
        TEXT Id PK
        TEXT Email
        TEXT PasswordHash
    }
    Students {
        INTEGER Id PK
        TEXT FullName
        TEXT Email UK
        TEXT UserId FK
        TEXT RegisteredAt
        INTEGER IsActive
    }
    Courses {
        INTEGER Id PK
        TEXT Title
        TEXT Description
        TEXT Category
        INTEGER WorkloadHours
        TEXT CreatedAt
    }
    Enrollments {
        INTEGER Id PK
        INTEGER StudentId FK
        INTEGER CourseId FK
        INTEGER Status
        TEXT EnrolledAt
    }
```

`Enrollments` é uma tabela de junção explícita: além das duas FKs ela guarda status e data, por isso virou entidade própria em vez de um relacionamento muitos-para-muitos implícito.

## Courses

| Coluna | Tipo C# | Tipo SQLite | Regras |
| --- | --- | --- | --- |
| Id | int | INTEGER | PK, autoincremento |
| Title | string | TEXT | obrigatório, até 100 caracteres (mínimo de 3 validado na API) |
| Description | string | TEXT | obrigatório, até 2000 caracteres |
| Category | string | TEXT | obrigatório, até 50 caracteres |
| WorkloadHours | int | INTEGER | obrigatório (maior que zero validado na API) |
| CreatedAt | DateTime | TEXT | preenchido pela API no momento da criação (UTC) |

Índices:

- `IX_Courses_Category` — a listagem pública filtra por categoria, é a consulta mais frequente.
- `IX_Courses_Title` — usado na busca por título.

## Students

| Coluna | Tipo C# | Tipo SQLite | Regras |
| --- | --- | --- | --- |
| Id | int | INTEGER | PK, autoincremento |
| FullName | string | TEXT | obrigatório, até 150 caracteres |
| Email | string | TEXT | obrigatório, até 256 caracteres, único (formato validado na API) |
| UserId | string | TEXT | FK para `AspNetUsers.Id`, obrigatório, único |
| RegisteredAt | DateTime | TEXT | preenchido pela API no cadastro (UTC) |
| IsActive | bool | INTEGER | padrão `true` definido na entidade, não no banco; desativar é soft delete |

Índices e restrições:

- `IX_Students_Email` — único, atende ao requisito de e-mail único.
- `IX_Students_UserId` — único, garante um perfil de estudante por usuário.

O e-mail fica duplicado entre `AspNetUsers` e `Students` de propósito: o Identity usa o dele para login, e o do `Students` é o dado de contato do perfil. Quem manda na autenticação é o Identity.

## Enrollments

| Coluna | Tipo C# | Tipo SQLite | Regras |
| --- | --- | --- | --- |
| Id | int | INTEGER | PK, autoincremento |
| StudentId | int | INTEGER | FK para `Students.Id`, obrigatório |
| CourseId | int | INTEGER | FK para `Courses.Id`, obrigatório |
| Status | EnrollmentStatus | INTEGER | `1 = Active`, `2 = Cancelled`; padrão `Active` definido na entidade, não no banco |
| EnrolledAt | DateTime | TEXT | preenchido pela API na matrícula (UTC) |

Índices e restrições:

- `IX_Enrollments_StudentId_CourseId` — único, é o que impede matrícula duplicada no banco. A API também checa antes para devolver 409 com mensagem em vez de estourar exceção.
- `IX_Enrollments_CourseId` — criado automaticamente pelo EF Core por causa da FK; serve para contar e listar os matriculados de um curso.

## Relacionamentos e comportamento de exclusão

| Relacionamento | Cardinalidade | OnDelete | Motivo |
| --- | --- | --- | --- |
| Student → Enrollments | 1..N | Cascade | apagar o estudante não deve deixar matrícula órfã |
| Course → Enrollments | 1..N | Restrict | curso com matrícula não pode ser apagado; a API devolve 409 |
| AspNetUsers → Student | 1..0..1 | Cascade | o perfil só existe se o usuário existir |

## Regras de negócio que o banco não cobre

Ficam na camada de aplicação, validadas antes de chegar ao `SaveChanges`:

- cancelar uma matrícula muda o `Status` para `Cancelled`, não apaga a linha — o histórico interessa;
- uma matrícula cancelada não libera uma nova matrícula no mesmo curso, porque o índice único olha só o par estudante/curso. Rematricular reativa a linha existente;
- estudante inativo (`IsActive = false`) não pode se matricular;
- só o próprio estudante ou um Admin enxerga as matrículas de um estudante.

## Identity

As tabelas do Identity (`AspNetUsers`, `AspNetRoles`, `AspNetUserRoles` e as demais) vêm da herança de `IdentityDbContext` e são criadas na mesma migration. Os papéis usados são `Admin`, `Instructor` e `Student`.

O `EmailIndex` de `AspNetUsers` foi alterado para único no `OnModelCreating`. Por padrão o Identity só garante e-mail único na validação do `UserManager` (`RequireUniqueEmail`), e o índice do banco fica não único — duas requisições simultâneas conseguiriam passar.

`Student` ficou como entidade separada, referenciando o `UserId`, em vez de pendurar os dados do perfil direto no usuário do Identity. Assim o domínio não depende das classes do Identity e dá para cadastrar um estudante sem mexer na tabela de autenticação.
