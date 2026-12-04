# Bootcamp POO com Java — DIO

![Bootcamp POO](../../../docs/capas/56-bootcamp-poo.png)

Resolução do desafio **Abstraindo um Bootcamp Usando Orientação a Objetos em Java** da DIO, a partir do projeto de referência [`cami-la/desafio-poo-dio`](https://github.com/cami-la/desafio-poo-dio). O cenário: modelar um bootcamp com cursos e mentorias, em que devs se inscrevem, concluem conteúdos e acumulam XP.

## Desafio proposto

- [x] **Abstração:** `Conteudo`, `Curso`, `Mentoria`, `Bootcamp` e `Dev` representam o domínio de um bootcamp real.
- [x] **Encapsulamento:** atributos privados, acessados por getters e setters.
- [x] **Herança:** `Curso` e `Mentoria` herdam título, descrição e `XP_PADRAO` de `Conteudo`, que é abstrata.
- [x] **Polimorfismo:** `calcularXp()` muda conforme o tipo, e o `Dev` soma o XP tratando tudo como `Conteudo`.
- [x] **Bootcamp:** nome, descrição, data inicial, data final (45 dias depois), devs inscritos e conteúdos.
- [x] **Dev:** inscrição no bootcamp, progresso conteúdo a conteúdo e cálculo do XP total.
- [x] **`Main`:** imprime conteúdos inscritos e concluídos e o XP de dois devs fictícios.
- [x] **Evoluções** implementadas na pasta `melhorando-repos/`.

## Estrutura

- [`DesafioBootcampPoo/`](DesafioBootcampPoo/) — **Primeira entrega, fiel à referência:**
  - Mesmas classes no pacote `br.com.dio.desafio.dominio` e `Main` no pacote padrão.
  - Bianca conclui 2 dos 3 conteúdos (**120 XP**); Otavio conclui os 3 (**150 XP**).
  - Build com Maven (Java 21); a saída do `Main` (`XP:150.0`) pode ser conferida com `grep` no CI.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução em Java 21:**
  - `sealed class Conteudo` com `Curso`, `Mentoria` e `DesafioDeProjeto`, cada um com sua regra de XP e horas.
  - `Clock` injetável, período do bootcamp e prazo de inscrição.
  - Progresso em ordem, com percentual, mentoria liberada só na data e certificado ao concluir.
  - Ranking de devs por XP, com empate dividindo a posição.
  - Identidade estável do `Dev`, coleções imutáveis e exceções de domínio.
  - 35 testes JUnit 5, com 100% de linhas (240/240) e branches (69/69) exigidos pelo JaCoCo.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

```mermaid
classDiagram
    direction TB
    class Conteudo {
        <<abstract sealed>>
        +XP_PADRAO int
        +titulo() String
        +xp()* int
        +horas()* int
        +disponivelEm(LocalDate) boolean
        +resumo() String
    }
    class Curso {
        <<final>>
        -cargaHoraria int
    }
    class Mentoria {
        <<final>>
        -data LocalDate
    }
    class DesafioDeProjeto {
        <<final>>
        -dificuldade Dificuldade
    }
    class Bootcamp {
        <<final>>
        -periodo Periodo
        -inscricoesAte LocalDate
        -conteudos List~Conteudo~
        -relogio Clock
        +ranking() List~PosicaoRanking~
    }
    class Dev {
        <<final>>
        -usuario String
        -nome String
        +inscrever(Bootcamp) Matricula
        +progredir(Bootcamp) Conteudo
        +xpTotal() int
    }
    class Matricula {
        <<final>>
        -conclusoes List~Conclusao~
        +percentual() int
        +certificado() Certificado
    }
    Conteudo <|-- Curso
    Conteudo <|-- Mentoria
    Conteudo <|-- DesafioDeProjeto
    Bootcamp "1" *-- "*" Conteudo
    Bootcamp "1" o-- "*" Matricula
    Dev "1" o-- "*" Matricula
```

## Primeira entrega x versão avançada

| Aspecto | `DesafioBootcampPoo/` | `melhorando-repos/` |
|---|---|---|
| Identidade do `Dev` | `equals`/`hashCode` usam as coleções de conteúdos; depois de `progredir()`, o dev "some" do `HashSet` do bootcamp | Identidade pelo `usuario`, imutável; o mesmo dev não se inscreve duas vezes |
| Datas | `LocalDate.now()` fixo na criação; impossível testar prazos | `Clock` injetado; período, prazo de inscrição e data da mentoria validados |
| Conteúdos | Getters devolvem os `Set` internos; qualquer um adiciona ou remove | Lista definida no builder e exposta como cópia imutável |
| Progresso | Sem conteúdo, só imprime em `System.err` | `ProgressoRecusadoException` com motivo claro |
| XP | `double` e só dois tipos | `int`, hierarquia selada com três tipos e `switch` exaustivo |
| Extras | — | Percentual, certificado e ranking |
| Testes | Execução do `Main` no CI | 35 testes, 100% de linhas e branches, `-Xlint:all -Werror` |

## Execução

```powershell
cd DesafioBootcampPoo
mvn -B verify
java -cp target/classes Main

cd ../melhorando-repos
mvn -B verify                            # 35 testes, 100% de cobertura
java -jar target/bootcamp-poo-2.0.0.jar  # roteiro de demonstração
```
