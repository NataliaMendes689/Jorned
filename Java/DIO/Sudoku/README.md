# Sudoku no Terminal (Java) — DIO

Implementação do desafio de projeto **Sudoku em Java** da trilha Java da DIO, baseado em [`digitalinnovationone/sudoku`](https://github.com/digitalinnovationone/sudoku) (branch `main`, versão de terminal). O projeto consolida orientação a objetos, estruturas de dados, métodos/classes e entrada/saída pelo terminal.

## Estrutura

- [`DesafioSudoku/`](DesafioSudoku/) — **Primeira entrega (fiel ao desafio oficial):** projeto Maven (Java 21, sem dependências externas) com `Space` (valor esperado, atual e indicação de fixo), `Board`, `GameStatusEnum` (`não iniciado`, `incompleto`, `completo`), `BoardTemplate`, `NumberText` e `Main` com o menu oficial de 8 opções.
- [`sample-board.txt`](sample-board.txt) — os 81 argumentos do exemplo oficial.

## Formato dos argumentos

Cada posição é um token `col,linha;valor,fixo`. `fixo=true` indica uma pista que não pode ser alterada.

```text
0,0;4,false 1,0;7,false 2,0;9,true ...
```

## Como executar

```powershell
cd DesafioSudoku
mvn -B -q package
java -cp target/classes br.com.dio.Main (Get-Content ../sample-board.txt)
```

Menu: 1 iniciar, 2 colocar número, 3 remover número, 4 visualizar, 5 status, 6 limpar, 7 finalizar, 8 sair.
