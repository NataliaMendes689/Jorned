# Contador — `melhorando-repos`

Evolução da [primeira entrega](../DesafioContador/). As mensagens e a regra são as do enunciado. O que muda é o que acontece nos casos que o enunciado não cobre.

```mermaid
flowchart LR
    Terminal["Terminal<br/>pergunta de novo se inválido"] --> Parametros["Parametros<br/>texto → int"]
    Args["Contador 12 30"] --> Parametros
    Parametros --> Intervalo["Intervalo.de<br/>regra + limite"]
    Intervalo --> Saida["Imprimindo o número 1..n"]
    Intervalo -- ParametrosInvalidosException --> Terminal
```

## Evoluções aplicadas

| Primeira entrega (`DesafioContador/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Parâmetro inválido encerra o programa com a mensagem | Mostra a mensagem e pergunta o par de novo |
| Uma letra derruba o programa com `InputMismatchException` | Mensagem dizendo qual parâmetro e o que foi digitado |
| `Integer.MIN_VALUE` e `Integer.MAX_VALUE` estouram a subtração e não imprimem nada | Diferença em `long` e teto de 100.000 linhas, para um erro de digitação não travar o terminal |
| Parâmetros iguais terminam sem dizer nada | Avisa que não há números para imprimir |
| Só modo interativo | Também roda por `main args`: `Contador 12 30` |
| Ctrl+D no meio deixa uma exceção na tela | Código de saída 1 para entrada encerrada e 2 para argumentos inválidos |
| Sem testes | 22 testes JUnit 5, `-Xlint:all -Werror` e JaCoCo exigindo 100% de linhas e branches |

`Contador` é só a casca do `main`: liga `System.in/out` à `Aplicacao` e chama `System.exit`, e por isso é a única classe fora da cobertura.

## Como usar

```powershell
mvn -B verify
java -jar target/contador-terminal-2.0.0.jar
java -jar target/contador-terminal-2.0.0.jar 12 30
```

```text
Digite o primeiro parâmetro
30
Digite o segundo parâmetro
12
O segundo parâmetro deve ser maior que o primeiro. Vamos de novo.
Digite o primeiro parâmetro
...
```
