# ContaBanco no Terminal (Java) — DIO

![Conta Banco](../../../docs/capas/41-conta-banco.png)

Resolução do desafio de **Sintaxe** da [Trilha Java Básico da DIO](https://github.com/digitalinnovationone/trilha-java-basico/tree/main/desafios/sintaxe). O programa recebe pelo terminal os dados de uma conta bancária e exibe uma mensagem de boas-vindas. O desafio pratica declaração de variáveis, a classe `Scanner` e concatenação com `String.concat`.

## Desafio proposto

- [x] **Projeto `ContaBanco` com a classe `ContaTerminal.java`**, que concentra toda a codificação.
- [x] **Variáveis com os tipos pedidos:** número inteiro, agência e nome como texto, saldo decimal (tabela abaixo).
- [x] **Entrada pelo terminal com `Scanner`:** antes de cada campo, o programa diz qual informação está pedindo.
- [x] **Mensagem final montada com `String.concat`:** *"Olá [Nome Cliente], obrigado por criar uma conta em nosso banco, sua agência é [Agencia], conta [Numero] e seu saldo [Saldo] já está disponível para saque"*.

| Atributo | Tipo | Exemplo |
|---|---|---|
| Número | `int` | 1021 |
| Agência | `String` | 067-8 |
| Nome do cliente | `String` | MARIO ANDRADE |
| Saldo | `double` | 237.48 |

## Estrutura

- [`DesafioContaBanco/`](DesafioContaBanco/): **primeira entrega, fiel ao enunciado.** É um projeto Maven com Java 21 e uma única classe, [`ContaTerminal.java`](DesafioContaBanco/src/main/java/ContaTerminal.java). Ela pergunta cada campo e monta a mensagem final só com `concat`.
- [`melhorando-repos/`](melhorando-repos/): **evolução em Java 21.**
  - Validação campo a campo, que pergunta de novo em vez de quebrar.
  - Saldo em `BigDecimal`, aceitando ponto ou vírgula e exibido como `R$ 237,48`.
  - `record Conta` que garante as próprias regras na construção.
  - Modo não interativo por `main args` e códigos de saída para uso em scripts.
  - 36 testes JUnit 5 com 100% de cobertura de linhas e branches, exigida pelo JaCoCo.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

```powershell
cd DesafioContaBanco
mvn -B verify
java -cp target/classes ContaTerminal

cd ../melhorando-repos
mvn -B verify                       # 36 testes, 100% de cobertura
java -jar target/conta-banco-terminal-2.0.0.jar --numero 1021 --agencia 067-8 --nome "MARIO ANDRADE" --saldo 237,48
```

```text
Por favor, digite o número da Conta !
1021
Por favor, digite o número da Agência !
067-8
Por favor, digite o seu Nome !
MARIO ANDRADE
Por favor, digite o seu Saldo !
237.48
Olá MARIO ANDRADE, obrigado por criar uma conta em nosso banco, sua agência é 067-8, conta 1021 e seu saldo 237.48 já está disponível para saque.
```

Dois detalhes de sintaxe que o enunciado esconde:

- **`nextInt()` não consome o ENTER.** Sem o `scanner.nextLine()` logo depois dele, a pergunta da agência recebe uma linha vazia.
- **O `Scanner` segue o idioma do sistema.** Num Windows em português, ele espera `237,48`, e o `237.48` do enunciado gera `InputMismatchException`. Por isso a primeira entrega fixa `Locale.US`.
