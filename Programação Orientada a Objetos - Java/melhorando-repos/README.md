# Programação Orientada a Objetos — Java 21 (`melhorando-repos`)

Reestruturação moderna em **Java 21**, **Maven** e **JUnit 5** dos exercícios da pasta [`Criando a sua primeira aplicação`](../Criando%20a%20sua%20primeira%20aplica%C3%A7%C3%A3o/), mantendo todos os fontes originais intactos e aplicando `record`s, `sealed` classes/interfaces, *pattern matching* em `switch`, `BigDecimal`/`BigInteger` e Java Streams.

## Mapeamento de melhorias

| Exercício original | Solução moderna (`melhorando-repos/`) |
|---|---|
| `DesafioContaBancaria` (`double` + campos `static`) & `Polimorfismo/ContaBancaria` | [`banking/`](src/main/java/br/com/jorned/poo/banking/): value object `Money` (`BigDecimal`), `sealed abstract class BankAccount`, `CheckingAccount`, `SavingsAccount`, extrato imutável `Transaction` e exceções de domínio |
| `ScreenMatch` & `Fase2/Filme` | [`screenmatch/`](src/main/java/br/com/jorned/poo/screenmatch/): `sealed interface CatalogItem`, records `Movie`/`Series` e `CatalogAnalytics` com Streams |
| `Fase1` (`Fatorial`, `CalcAreas`, `Celsius_Fahrenheit`) & `Polimorfismo/NumerosPrimos` | [`math/`](src/main/java/br/com/jorned/poo/math/): `PrimeEngine` (Crivo de Eratóstenes + teste $6k \pm 1$) e `MathChallenges` (`BigInteger`, `TemperatureUnit`, `Shape` com `switch` pattern matching) |
| `Polimorfismo/Animal` & `Polimorfismo/Carro` | [`polymorphism/`](src/main/java/br/com/jorned/poo/polymorphism/): `sealed interface Animal` (`Dog`/`Cat`) e `CarPriceAnalyzer` com `PriceSummary` |

## Como executar

```powershell
mvn -B test
```
