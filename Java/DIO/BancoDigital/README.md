# Banco Digital com Java e Orientação a Objetos — DIO

![Banco Digital](../../../docs/capas/51-banco-digital.png)

Resolução do desafio **Criando um Banco Digital com Java e Orientação a Objetos** da DIO, a partir do projeto de referência [`falvojr/lab-banco-digital-oo`](https://github.com/falvojr/lab-banco-digital-oo). O cenário: *"um banco oferece aos seus clientes dois tipos de contas (corrente e poupança), as quais possuem as funcionalidades de depósito, saque e transferência entre contas da própria instituição"*.

## Desafio proposto

- [x] **Abstração:** `Cliente`, `Banco`, `Conta` e a interface `IConta` modelam o domínio bancário.
- [x] **Encapsulamento:** atributos privados ou protegidos, com o saldo alterado só pelas operações.
- [x] **Herança:** `ContaCorrente` e `ContaPoupanca` herdam de `Conta`, que é abstrata.
- [x] **Polimorfismo:** `imprimirExtrato()` muda conforme o tipo e as contas são tratadas como `Conta`/`IConta`.
- [x] **Operações:** depósito, saque e transferência entre contas da instituição.
- [x] **Ir além** com evoluções e melhorias na pasta `melhorando-repos/`.

## Estrutura

- [`DesafioBancoDigital/`](DesafioBancoDigital/) — **Primeira entrega, fiel à referência:** as mesmas classes no pacote `br.com.dio.banco`, com `Banco` iniciando a lista de contas e um `Main` que monta o cenário (depósito de 100 na corrente e transferência para a poupança).
- [`melhorando-repos/`](melhorando-repos/) — **Evolução em Java 21:**
  - Dinheiro em centavos.
  - `sealed class Conta` com método template.
  - Cheque especial, tarifa e rendimento.
  - Extrato com histórico.
  - Transferência validada antes de qualquer débito.
  - CPF com dígitos verificadores.
  - No máximo uma conta de cada tipo por cliente.
  - 30 testes JUnit 5 com 100% de cobertura de linhas e branches exigida pelo JaCoCo.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

```mermaid
classDiagram
    direction TB
    class Banco {
        -contas Map~Integer, Conta~
        -proximoNumero int
        +abrirContaCorrente(Cliente, Dinheiro) ContaCorrente
        +abrirContaPoupanca(Cliente) ContaPoupanca
        +transferir(int, int, Dinheiro) void
        +renderPoupancas(BigDecimal) Dinheiro
    }
    class Conta {
        <<abstract sealed>>
        -saldo Dinheiro
        -lancamentos List~Transacao~
        +depositar(Dinheiro) void
        +sacar(Dinheiro) void
        +disponivel() Dinheiro
        #limite()* Dinheiro
        +extratoFormatado() String
    }
    class ContaCorrente {
        <<final>>
        -chequeEspecial Dinheiro
        +cobrarTarifa(Dinheiro, String) void
        +alterarChequeEspecial(Dinheiro) void
    }
    class ContaPoupanca {
        <<final>>
        +render(BigDecimal) Dinheiro
    }
    class Cliente {
        <<record>>
        nome String
        cpf Cpf
    }
    class Transacao {
        <<record>>
        tipo Tipo
        valor Dinheiro
        saldoApos Dinheiro
    }
    Banco "1" o-- "*" Conta
    Conta <|-- ContaCorrente
    Conta <|-- ContaPoupanca
    Conta --> Cliente : titular
    Conta "1" *-- "*" Transacao
```

## Primeira entrega x versão avançada

| Aspecto | `DesafioBancoDigital/` | `melhorando-repos/` |
|---|---|---|
| Valores | `double`: 0,1 + 0,2 vira 0,30000000000000004 | `Dinheiro` em centavos (`long`), com operações exatas e formato `R$ 1.234,56` |
| Saque | Aceita qualquer valor, inclusive negativo, e o saldo fica negativo | Valor positivo e limite: cheque especial na corrente, zero na poupança |
| Transferência | Debita e depois credita sem validar nada | Valida contas, valor e saldo antes de qualquer lançamento; recusa sem efeito colateral |
| Numeração | `static int SEQUENCIAL`, compartilhado por toda a JVM | Sequência por instância de `Banco` |
| Hierarquia | `abstract class`, qualquer um pode estender | `sealed` com `final` nas filhas e `switch` exaustivo sem `default` |
| Extrato | Só o saldo atual | Histórico com data, descrição, valor e saldo após cada lançamento; CPF mascarado |
| Cliente | Só o nome, mutável | `record` com CPF validado; uma conta de cada tipo por cliente |
| Testes | Execução do `Main` no CI | 30 testes, 100% de cobertura de linhas e branches, `-Xlint:all -Werror` |

## Execução

```powershell
cd DesafioBancoDigital
mvn -B verify
java -cp target/classes br.com.dio.banco.Main

cd ../melhorando-repos
mvn -B verify                                  # 30 testes, 100% de cobertura
java -jar target/banco-digital-poo-2.0.0.jar   # roteiro de demonstração
```
