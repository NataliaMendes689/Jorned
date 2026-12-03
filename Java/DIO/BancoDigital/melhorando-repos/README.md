# Banco Digital POO — `melhorando-repos`

Evolução da [primeira entrega](../DesafioBancoDigital/) em **Java 21**, mantendo os quatro pilares do desafio e corrigindo os pontos em que o modelo de referência deixava o banco num estado inválido.

## Como cada pilar aparece

- **Abstração:** `Banco` é o agregado que abre contas e transfere. `Conta` define o comportamento comum, e `Dinheiro`, `Cpf`, `Cliente` e `Transacao` são valores imutáveis (`record`).
- **Encapsulamento:** o saldo só muda por `lancar`, que é `final` e visível só no pacote, e cada mudança gera uma `Transacao`. Os construtores das contas também são do pacote, então só o `Banco` abre contas e garante numeração e regras de titularidade. `extrato()` e `contas()` devolvem cópias somente leitura.
- **Herança:** `Conta` é `abstract sealed ... permits ContaCorrente, ContaPoupanca`, e as filhas são `final`. A hierarquia fica fechada e documentada no próprio tipo.
- **Polimorfismo:** `sacar` é um **método template**. A regra (`valor <= saldo + limite()`) é única, e cada conta só responde `limite()`: o cheque especial na corrente, zero na poupança. `Banco.renderPoupancas` usa `switch` com *pattern matching* exaustivo sobre a hierarquia selada, sem `default`.

## Regras de negócio

| Regra | Onde |
|---|---|
| Valores em centavos; `Dinheiro.de("1.005")` é recusado | `Dinheiro` |
| Depósito, saque, tarifa e transferência exigem valor positivo | `Conta.exigirPositivo` |
| Corrente pode usar o cheque especial; poupança nunca fica negativa | `limite()` em cada conta |
| O cheque especial não pode ser reduzido abaixo do valor já utilizado | `ContaCorrente.alterarChequeEspecial` |
| Rendimento sobre saldo positivo, arredondado pelo método do banqueiro; sem lançamento quando o valor arredonda para zero | `ContaPoupanca.render` |
| Transferência valida origem, destino, valor e disponível **antes** de lançar; recusada, não altera nenhum saldo | `Banco.transferir` |
| Um cliente tem no máximo uma conta de cada tipo; o mesmo CPF não pode aparecer com outro nome | `Banco.exigirNovoProduto` |
| CPF com dígitos verificadores, sem sequências repetidas, mascarado no extrato | `Cpf` |
| Data dos lançamentos vinda de um `Clock` injetado (testes determinísticos) | `Banco` → `Conta` |

## Demonstração

```text
Recusada: saldo insuficiente: solicitado R$ 700,00, disponível R$ 650,00
=== Extrato Conta Corrente ===
Titular: Ana Souza (CPF ***.079.853-**)
Agência 0001 | Conta 000001
03/12/2026 19:36  Depósito                          R$ 1.500,00  saldo    R$ 1.500,00
03/12/2026 19:36  Transferência para conta 2       -R$ 1.000,00  saldo      R$ 500,00
03/12/2026 19:36  Transferência para conta 3         -R$ 650,00  saldo     -R$ 150,00
03/12/2026 19:36  Tarifa mensal                       -R$ 12,90  saldo     -R$ 162,90
Saldo: -R$ 162,90 | Disponível: R$ 37,10

=== Extrato Conta Poupança ===
Titular: Ana Souza (CPF ***.079.853-**)
Agência 0001 | Conta 000002
03/12/2026 19:36  Transferência da conta 1          R$ 1.000,00  saldo    R$ 1.000,00
03/12/2026 19:36  Rendimento                            R$ 5,00  saldo    R$ 1.005,00
Saldo: R$ 1.005,00 | Disponível: R$ 1.005,00
```

Os nomes e CPFs são sintéticos, gerados só para a demonstração e os testes.

## Testes

São 30 testes JUnit 5 em `ValoresTest` (dinheiro, CPF e cliente), `ContaTest` (operações, limites, tarifa, rendimento e extrato) e `BancoTest` (numeração, titularidade, transferências aceitas e recusadas, rendimento e consultas). O `mvn verify` falha abaixo de 100% de cobertura de linhas e branches e compila com `-Xlint:all -Werror`. Só a classe `Demonstracao`, que apenas imprime o roteiro, fica fora da cobertura.

```powershell
mvn -B verify
java -jar target/banco-digital-poo-2.0.0.jar
```
