# Contador (Java) — DIO

![Contador](../../../docs/capas/42-contador.png)

Resolução do desafio de **Controle de Fluxo** da [Trilha Java Básico da DIO](https://github.com/digitalinnovationone/trilha-java-basico/tree/main/desafios/controle-fluxo). O programa recebe dois parâmetros pelo terminal e imprime uma contagem com o tamanho da diferença entre eles. O desafio pratica `if`, `for` e exceção própria.

## Desafio proposto

- [x] **Classe `Contador.java`** que recebe dois parâmetros inteiros pelo terminal.
- [x] **Exceção customizada `ParametrosInvalidosException`**, lançada quando o primeiro parâmetro é maior que o segundo, com a mensagem *"O segundo parâmetro deve ser maior que o primeiro"*.
- [x] **Laço `for`** que imprime de 1 até a diferença entre os parâmetros: com 12 e 30, imprime *"Imprimindo o número 1"* até *"Imprimindo o número 18"*.

## Estrutura

- [`DesafioContador/`](DesafioContador/): **primeira entrega, fiel ao enunciado.** É um projeto Maven com Java 21 com [`Contador.java`](DesafioContador/src/main/java/Contador.java) e [`ParametrosInvalidosException.java`](DesafioContador/src/main/java/ParametrosInvalidosException.java).
- [`melhorando-repos/`](melhorando-repos/): **evolução em Java 21.**
  - Pergunta de novo quando o par é inválido ou quando o texto não é um número, em vez de encerrar.
  - Diferença calculada em `long`, sem estouro nos extremos do `int`, e teto de 100.000 linhas.
  - Aviso explícito quando os parâmetros são iguais.
  - Modo não interativo `Contador 12 30` e códigos de saída para uso em scripts.
  - 22 testes JUnit 5 com 100% de cobertura de linhas e branches, exigida pelo JaCoCo.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Execução

```powershell
cd DesafioContador
mvn -B verify
java -cp target/classes Contador

cd ../melhorando-repos
mvn -B verify                       # 22 testes, 100% de cobertura
java -jar target/contador-terminal-2.0.0.jar 12 30
```

```text
Digite o primeiro parâmetro
12
Digite o segundo parâmetro
30
Imprimindo o número 1
...
Imprimindo o número 18
```

Com `30` e `12`, a primeira entrega captura a `ParametrosInvalidosException` e mostra *"O segundo parâmetro deve ser maior que o primeiro"*. A exceção é *checked*, então o compilador obriga o `main` a tratá-la.
