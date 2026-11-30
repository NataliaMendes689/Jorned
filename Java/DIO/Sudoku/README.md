# Sudoku no Terminal (Java) — DIO

![Sudoku Java](../../../docs/capas/16-sudoku-java.png)

Implementação do desafio de projeto **Sudoku em Java** da trilha Java da DIO, baseado em [`digitalinnovationone/sudoku`](https://github.com/digitalinnovationone/sudoku) (branch `main`, versão de terminal). O projeto consolida orientação a objetos, estruturas de dados, métodos/classes e entrada/saída pelo terminal.

## Estrutura

- [`DesafioSudoku/`](DesafioSudoku/) — **Primeira entrega (fiel ao desafio oficial):** projeto Maven (Java 21, sem dependências externas) com `Space` (valor esperado, atual e indicação de fixo), `Board`, `GameStatusEnum` (`não iniciado`, `incompleto`, `completo`), `BoardTemplate`, `NumberText` e `Main` com o menu oficial de 8 opções.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução profissional em Java 21:** `Board` imutável com jogadas copy-on-write, células modeladas como `sealed interface` com `record`s (`Empty`, `Given`, `Filled`), `BoardParser` com mensagens de erro precisas, detecção de conflitos de linha/coluna/bloco, solver por backtracking com heurística da célula mais restrita e dica de jogada, `GameService` sem I/O, UI de console sobre portas `GameInput`/`GameOutput`, compilação com `-Xlint:all -Werror` e 37 testes **JUnit 5**.
- [`sample-board.txt`](sample-board.txt) — os 81 argumentos do exemplo oficial, usados como massa de testes.

## Formato dos argumentos

Cada posição é um token `col,linha;valor,fixo`. `fixo=true` indica uma pista que não pode ser alterada.

```text
0,0;4,false 1,0;7,false 2,0;9,true ...
```

Verificação do exemplo oficial: os 81 valores formam uma grade resolvida **válida** (nenhum conflito em linhas, colunas ou blocos), com 33 pistas fixas. As 33 pistas levam a uma solução **única**, confirmada pelo solver nos testes.

## Arquitetura da versão melhorada

```mermaid
flowchart LR
    Args[args col,linha;valor,fixo] --> Parser[BoardParser]
    Parser --> Puzzle[Puzzle: start + reference]
    Puzzle --> Service[GameService]
    Service --> Board[Board imutável]
    Board --> Rules[conflicts / candidates]
    Service --> Solver[Solver backtracking]
    UI[ConsoleUi] --> Service
    UI --> In[GameInput]
    UI --> Out[GameOutput]
```

## Antes e depois

| Aspecto | Primeira entrega | melhorando-repos |
| --- | --- | --- |
| Tabuleiro | Listas mutáveis de `Space` | `Board` imutável, jogada devolve novo tabuleiro |
| Células | Classe com `Integer` anulável | `sealed interface Cell` com `Empty`, `Given`, `Filled` |
| Erros | Compara com o gabarito informado | Conflitos de linha, coluna e bloco com localização |
| Argumentos | `split` sem validação | `BoardParser` com mensagem por token inválido |
| Ajuda | Nenhuma | Solver com backtracking e dica (opção 9) |
| I/O | `Scanner` estático em `Main` | Portas `GameInput`/`GameOutput`, UI testável |
| Qualidade | Sem testes | 37 testes JUnit 5 e `-Xlint:all -Werror` |

## Como executar e testar

```powershell
# Primeira entrega
cd DesafioSudoku
mvn -B -q package
java -cp target/classes br.com.dio.Main (Get-Content ../sample-board.txt)

# Versão melhorada
cd ../melhorando-repos
mvn -B verify
java -cp target/classes br.com.dio.sudoku.App (Get-Content ../sample-board.txt)
```

O CI em [`java-dio-ci.yml`](../../../.github/workflows/java-dio-ci.yml) compila e testa os dois projetos com Temurin 21.
