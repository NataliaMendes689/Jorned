# Academia Digital com Spring Data JPA — DIO

![Academia Digital](../../../docs/capas/66-academia-digital.png)

Resolução do desafio **Explorando Spring Data JPA** da DIO: uma API RESTful de academia de ginástica com foco no mapeamento objeto-relacional (ORM) das entidades. A referência é o projeto da expert [`cami-la/academia-digital`](https://github.com/cami-la/academia-digital). Os dados usados são fictícios.

## Desafio proposto

- [x] **Entidades JPA:** `Aluno`, `AvaliacaoFisica` e `Matricula` com seus relacionamentos.
- [x] **Repositórios Spring Data:** queries derivadas do nome do método e `@Query`.
- [x] **API REST:** controllers, services e formulários com Bean Validation.
- [x] **Extras na evolução:** DTOs, cascade e orphanRemoval corretos, sem N+1, CPF único, paginação, Flyway e Problem Details.

## Modelo de entidades

```mermaid
erDiagram
    ALUNOS ||--o{ AVALIACOES_FISICAS : "tem (cascade ALL + orphanRemoval)"
    ALUNOS ||--o| MATRICULAS : "possui no máximo uma"
    ALUNOS {
        bigint id PK
        varchar nome
        varchar cpf UK
        varchar bairro
        date data_de_nascimento
    }
    AVALIACOES_FISICAS {
        bigint id PK
        bigint aluno_id FK
        timestamp data_da_avaliacao
        double peso
        double altura
    }
    MATRICULAS {
        bigint id PK
        bigint aluno_id FK "único"
        timestamp data_da_matricula
    }
```

## Estrutura

- [`DesafioAcademia/`](DesafioAcademia/) — **Primeira entrega, fiel ao projeto da aula:**
  - `entity`: `Aluno` (`@OneToMany` para avaliações), `AvaliacaoFisica` (`@ManyToOne`) e `Matricula` (`@OneToOne`).
  - `entity/form`: `AlunoForm`, `AvaliacaoFisicaForm`, `MatriculaForm` e os formulários de atualização, com Bean Validation.
  - `repository`: `findByDataDeNascimento` (query derivada) e `findAlunosMatriculadosBairro` (SQL nativo).
  - `service` e `controller`: os mesmos endpoints da aula, que devolvem as próprias entidades.
  - Troquei o PostgreSQL pelo **H2 em memória**, para a API rodar sem instalar banco. O Lombok saiu, e getters e setters ficaram escritos à mão; as datas usam `@JsonFormat` no lugar dos serializadores Jackson personalizados.
  - Um teste de fumaça sobe o contexto e faz um cadastro e uma busca com MockMvc.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução com Spring Boot 3.5 e Java 21:**

| Melhoria | Como |
|---|---|
| DTOs | Records de entrada e saída; nenhuma entidade sai pela API |
| Cascade | `Aluno` → avaliações com `cascade = ALL` e `orphanRemoval`; a matrícula não apaga mais o aluno, como fazia o `CascadeType.ALL` da aula |
| Fetch | Relações `LAZY`; listagens com `@EntityGraph` ou `join fetch`, sem N+1 |
| Prova do N+1 | `@DataJpaTest` conta os SQL pelas estatísticas do Hibernate: `findAll` gera 1 + N consultas, a versão com grafo gera 1 |
| CPF | Validação do dígito com `@CPF`, gravado só com dígitos e único (409 se repetir) |
| Datas | Nascimento no passado e idade mínima de 12 anos (422) |
| Filtros | Alunos por intervalo de nascimento (`nascidoDe`, `nascidoAte`) e matrículas por bairro |
| Paginação | `Pageable` em alunos e avaliações, com no máximo 50 itens por página |
| Erros | Problem Details (`application/problem+json`): 400, 404, 409 e 422 |
| Esquema | Migrations do Flyway; o Hibernate só confere o esquema (`ddl-auto=validate`) |

Outros detalhes da evolução:

- O cálculo do IMC fica na avaliação, e um `Clock` injetável fornece as datas.
- 18 testes (JUnit 5, MockMvc e `@DataJpaTest`) com H2.
- JaCoCo exige 100% de linhas (172/172) e branches (16/16); só a classe `main` fica de fora.

## Endpoints (evolução)

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/alunos` | Cadastra aluno (201 + `Location`) |
| `GET` | `/alunos?nascidoDe=&nascidoAte=&page=&size=&sort=` | Lista paginada com filtro de nascimento |
| `GET` | `/alunos/{id}` | Busca aluno |
| `PUT` | `/alunos/{id}` | Atualiza nome, bairro e nascimento |
| `DELETE` | `/alunos/{id}` | Exclui aluno, matrícula e avaliações |
| `GET` | `/alunos/{id}/avaliacoes` | Avaliações do aluno |
| `POST` | `/avaliacoes` | Registra avaliação física com IMC |
| `GET` | `/avaliacoes` | Lista paginada |
| `DELETE` | `/avaliacoes/{id}` | Remove avaliação (orphanRemoval) |
| `POST` | `/matriculas` | Matricula aluno (409 se já matriculado) |
| `GET` | `/matriculas?bairro=` | Lista matrículas, com filtro opcional por bairro |
| `DELETE` | `/matriculas/{id}` | Cancela matrícula sem apagar o aluno |

## Execução

```powershell
cd DesafioAcademia
mvn -B verify
java -jar target/academia-digital-1.0.0.jar        # porta 8081

cd ../melhorando-repos
mvn -B verify                                      # 18 testes, 100% de cobertura
java -jar target/academia-digital-jpa-2.0.0.jar    # porta 8080
```

```powershell
curl -X POST localhost:8080/alunos -H "Content-Type: application/json" -d '{"nome":"Bianca Rocha","cpf":"123.456.789-09","bairro":"Centro","dataDeNascimento":"1998-03-14"}'
curl -X POST localhost:8080/avaliacoes -H "Content-Type: application/json" -d '{"alunoId":1,"peso":72.0,"altura":1.70}'
curl -X POST localhost:8080/matriculas -H "Content-Type: application/json" -d '{"alunoId":1}'
curl "localhost:8080/alunos?nascidoDe=1990-01-01&size=10"
curl "localhost:8080/matriculas?bairro=Centro"
```

Na primeira entrega, as datas seguem o formato da aula (`dd/MM/yyyy`), por exemplo `GET localhost:8081/alunos?dataDeNascimento=14/03/1998`.

## Obs.

O link dos slides não estava disponível, então o projeto segue o código do repositório da expert.
