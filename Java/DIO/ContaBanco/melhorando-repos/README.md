# ContaBanco — `melhorando-repos`

Evolução da [primeira entrega](../DesafioContaBanco/). A mensagem final é a mesma do enunciado. O que muda é o que acontece antes dela: a entrada é validada campo a campo, o saldo vira dinheiro de verdade e o programa pode ser testado sem terminal.

```mermaid
flowchart LR
    Terminal["Terminal (Scanner da 1ª entrega)"] --> Cadastro["Cadastro<br/>pergunta de novo se inválido"]
    Args["--numero --agencia --nome --saldo"] --> Argumentos
    Cadastro --> Campos["Campos<br/>texto → valor tipado"]
    Argumentos --> Campos
    Campos --> Conta["record Conta<br/>invariantes na construção"]
    Conta --> Mensagem["Mensagem<br/>saldo em R$ pt-BR"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioContaBanco/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Uma letra no número derruba o programa com `InputMismatchException` | `Cadastro` mostra o motivo e pergunta o mesmo campo de novo |
| Saldo em `double`, onde `0.1 + 0.2` vira `0.30000000000000004` | `BigDecimal` com exatamente duas casas, normalizado no `record Conta` |
| `237.48` funciona, mas `237,48` quebra (depende de `Locale.US`) | Aceita ponto ou vírgula; recusa `1.234,56`, que é ambíguo, com uma mensagem explicando |
| Agência e nome aceitam qualquer texto, até vazio | Agência no formato `067-8` (dígito `X` aceito), nome com espaços normalizados, saldo nunca negativo |
| Saldo exibido como `237.48` | Saldo exibido como `R$ 237,48`, no formato brasileiro |
| Só modo interativo | Também roda por `main args`: `--numero 1021 --agencia 067-8 --nome "MARIO ANDRADE" --saldo 237.48` |
| Ctrl+D no meio deixa uma exceção na tela | Código de saída 1 para entrada encerrada e 2 para argumentos inválidos, prontos para script |
| Sem testes | 36 testes JUnit 5, `-Xlint:all -Werror` e JaCoCo exigindo 100% de linhas e branches |

`ContaTerminal` virou só a casca do `main`: liga `System.in/out` à classe `Aplicacao` e chama `System.exit`. Por isso é a única classe fora da cobertura. Toda a lógica recebe leitor e saída por parâmetro, e os testes simulam o que o usuário digitaria.

## Como usar

```powershell
mvn -B verify                       # compila, roda os 36 testes e confere a cobertura
java -jar target/conta-banco-terminal-2.0.0.jar
java -jar target/conta-banco-terminal-2.0.0.jar --numero 1021 --agencia 067-8 --nome "MARIO ANDRADE" --saldo 237,48
```

```text
Por favor, digite o número da Agência !
67-8
Entrada inválida: A agência deve ter o formato 067-8.
Por favor, digite o número da Agência !
067-8
...
Olá MARIO ANDRADE, obrigado por criar uma conta em nosso banco, sua agência é 067-8, conta 1021 e seu saldo R$ 237,48 já está disponível para saque.
```
