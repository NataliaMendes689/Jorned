# Bootcamp POO — `melhorando-repos`

Evolução da [primeira entrega](../DesafioBootcampPoo/) em **Java 21**. Os quatro pilares continuam no centro, mas o modelo deixa de aceitar estados inválidos e passa a ser testável.

## Problemas encontrados na referência

Cada item foi reproduzido contra a primeira entrega antes de ser corrigido.

| # | Problema na referência | Como foi resolvido |
|---|---|---|
| 1 | `Dev.equals`/`hashCode` usam `conteudosInscritos` e `conteudosConcluidos`. Depois de `progredir()`, o hash muda e `bootcamp.getDevsInscritos().contains(dev)` passa de `true` para `false`. | `Dev` tem identidade pelo `usuario`, normalizado e imutável. O hash não muda com o progresso. |
| 2 | `Bootcamp.equals`/`hashCode` também dependem de coleções mutáveis, incluindo os devs. | `Bootcamp` é uma entidade: igualdade por identidade. |
| 3 | `progredir()` sem conteúdo pendente só imprime em `System.err`; quem chama não sabe que falhou. | `ProgressoRecusadoException`, filha da `sealed` `RegraDeNegocioException`, com a mensagem do motivo. |
| 4 | Dá para inscrever e progredir a qualquer momento, antes do início ou depois do fim. | Prazo de inscrição (`inscricoesAte`) e progresso só dentro do `Periodo` do bootcamp. |
| 5 | `dataInicial = LocalDate.now()` fixo; prazos não podem ser testados. | `Clock` injetado no builder; `RelogioManual` avança os dias em testes e na demonstração. |
| 6 | Getters devolvem os `Set` internos. Um conteúdo incluído depois da inscrição não chega ao dev, e dá para marcar como concluído algo que nunca foi feito. | Conteúdos fixados no builder; tudo é exposto com `List.copyOf` ou visões imutáveis. O progresso só muda por `Matricula.progredir`. |
| 7 | Setters permitem carga horária negativa, título nulo e mentoria sem data. | Construtores validam tudo; campos `final`, sem setters. |
| 8 | XP em `double` e hierarquia aberta. | XP em `int`; `Conteudo` é `abstract sealed`, com filhas `final`. |
| 9 | O mesmo dev pode se inscrever duas vezes no bootcamp. | `InscricaoRecusadaException`, mesmo com outra instância do mesmo usuário. |

## Como cada pilar aparece

- **Abstração:** `Bootcamp` organiza período, prazo e conteúdos. `Matricula` liga um dev a um bootcamp e guarda o progresso. `Periodo`, `Conclusao`, `Certificado` e `PosicaoRanking` são `record`.
- **Encapsulamento:** sem setters. Só o `Bootcamp` cria matrículas (construtor do pacote) e só a `Matricula` registra conclusões. Coleções saem como cópias imutáveis.
- **Herança:** `Conteudo` é `abstract sealed ... permits Curso, Mentoria, DesafioDeProjeto`. As filhas são `final` e herdam título, descrição e `XP_PADRAO`.
- **Polimorfismo:** cada tipo responde `xp()`, `horas()` e `disponivelEm(data)`. `resumo()` usa `switch` com *pattern matching* exaustivo, sem `default`.

## Regras de XP e horas

| Conteúdo | XP | Horas | Disponível |
|---|---|---|---|
| `Curso` | `XP_PADRAO × cargaHoraria` (1 a 200 h) | carga horária | sempre |
| `Mentoria` | `XP_PADRAO + 20` = 30 | 2 | a partir da data da mentoria |
| `DesafioDeProjeto` | `50 × multiplicador` (básico 1, intermediário 2, avançado 3) | 4, 8 ou 16 | sempre |

## Regras de negócio

| Regra | Onde |
|---|---|
| Duração padrão de 45 dias, como na referência; de 1 a 365 dias | `Bootcamp.Builder` |
| Inscrições até 7 dias após o início, por padrão; o prazo não passa do fim | `Bootcamp.Builder`, `Bootcamp.matricular` |
| Pelo menos um conteúdo; títulos sem repetição (ignora maiúsculas) | `Bootcamp.Builder` |
| Mentoria marcada dentro do período do bootcamp | `Bootcamp.Builder` |
| Progresso em ordem, só dentro do período e sem pular a mentoria futura | `Matricula.progredir` |
| Percentual arredondado para baixo (2 de 3 = 66%) | `Matricula.percentual` |
| Certificado só com 100%, com horas, XP, data e código | `Matricula.certificado` |
| Ranking por XP decrescente; empate divide a posição (1, 2, 2, 4) e desempata por nome | `Bootcamp.ranking` |
| Usuário de 3 a 30 caracteres (`a-z`, `0-9`, `.`, `_`, `-`) | `Dev` |

## Demonstração

`java -jar target/bootcamp-poo-2.0.0.jar` simula a passagem dos dias com o `RelogioManual`:

```text
=== Bootcamp Java Developer (04/03/2030 a 18/04/2030, 4 conteúdos) ===
Inscrições até 11/03/2030 | carga horária 22h | XP máximo 250
  - Curso 'Fundamentos de Java' (8h, 80 XP)
  - Curso 'Coleções e Streams' (4h, 40 XP)
  - Mentoria 'Carreira em back-end' em 10/03/2030 (30 XP)
  - Desafio de projeto 'API de biblioteca' (intermediário, 100 XP)

--- 01/03/2030 ---
Inscritos: [Bianca Rocha (@bianca.rocha), Otavio Lins (@otavio_lins)]
Recusado: Bianca R. (@bianca.rocha) já está inscrito(a) no Bootcamp Java Developer
Recusado: O Bootcamp Java Developer só começa em 04/03/2030

--- 04/03/2030 ---
OK: Bianca Rocha concluiu Curso 'Fundamentos de Java' (8h, 80 XP)
OK: Bianca Rocha concluiu Curso 'Coleções e Streams' (4h, 40 XP)
Recusado: 'Carreira em back-end' ainda não está disponível em 04/03/2030
OK: Otavio Lins concluiu Curso 'Fundamentos de Java' (8h, 80 XP)

--- 12/03/2030 ---
Recusado: Inscrições do Bootcamp Java Developer encerradas em 11/03/2030
OK: Bianca Rocha concluiu Mentoria 'Carreira em back-end' em 10/03/2030 (30 XP)
OK: Bianca Rocha concluiu Desafio de projeto 'API de biblioteca' (intermediário, 100 XP)
Recusado: Bianca Rocha já concluiu todos os conteúdos do Bootcamp Java Developer
Recusado: Otavio Lins concluiu 25% do Bootcamp Java Developer; o certificado exige 100%
Recusado: Larissa Prado não está inscrito(a) no Bootcamp Java Developer

Ranking:
  1º Bianca Rocha      250 XP  100%
  2º Otavio Lins        80 XP   25%

Certificado CERT-A126DF61
Certificamos que Bianca Rocha concluiu o Bootcamp Java Developer em 12/03/2030,
com carga horária de 22h e 250 XP.

--- 21/04/2030 ---
Recusado: O Bootcamp Java Developer foi encerrado em 18/04/2030
Pendentes de Otavio Lins: 3
```

Nomes, usuários e conteúdos são fictícios, criados só para a demonstração e os testes.

## Testes

- **35 testes JUnit 5** em três classes:
  - `ConteudoTest` (10): XP e horas de cada tipo, disponibilidade da mentoria, `resumo()`, validações e `Periodo`.
  - `BootcampTest` (11): padrões do builder, validações, prazo de inscrição, duplicidade, imutabilidade, ranking com empates e `RelogioManual`.
  - `DevTest` (14): identidade estável, progresso em ordem, período, mentoria futura, certificado e XP em vários bootcamps.
- **Cobertura:** 100% de linhas (240/240) e de branches (69/69). O `mvn verify` falha abaixo disso.
- **Compilação** com `-Xlint:all -Werror`.
- Só a classe `Demonstracao`, que apenas imprime o roteiro, fica fora da cobertura.

```powershell
mvn -B verify
java -jar target/bootcamp-poo-2.0.0.jar
```
