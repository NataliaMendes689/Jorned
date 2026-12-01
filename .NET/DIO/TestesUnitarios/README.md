# Testes Unitários com C# — DIO Trilha .NET

![Testes Unitários C#](../../../docs/capas/26-testes-unitarios-dotnet.png)

Resolução do desafio de projeto **Implementando Validações de Testes Unitários com C#** da Formação .NET Developer (DIO), baseado em [`digitalinnovationone/trilha-net-testes-unitarios-desafio`](https://github.com/digitalinnovationone/trilha-net-testes-unitarios-desafio).

## Estrutura

- [`DesafioTestesUnitarios/`](DesafioTestesUnitarios/): **primeira entrega, fiel ao desafio oficial.** Mantém a solução e os projetos originais (`TestesUnitarios.Desafio.Console` e `TestesUnitarios.Desafio.Tests`), as classes `ValidacoesLista` e `ValidacoesString` sem alterações e os 10 testes xUnit pedidos, todos no padrão Arrange/Act/Assert. Foi migrada de .NET 6 para **.NET 10** com xUnit 2.9.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional em .NET 10.** Biblioteca `Validacoes.Core` com contratos explícitos, 63 testes xUnit (incluindo testes de propriedade com FsCheck), **100% de cobertura** de linhas e branches exigida no build e **100% de escore de mutação** com Stryker.NET. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

## Primeira entrega: testes implementados

| Classe de teste | Teste | O que foi corrigido em relação ao código oficial |
|---|---|---|
| `ValidacoesListaTests` | `NaoDeveConterONumero10NaLista` | Faltavam o Act e o `Assert.False` |
| `ValidacoesListaTests` | `DeveMultiplicarOsElementosDaListaPor2` | Faltava o atributo `[Fact]`, então o teste nunca rodava |
| `ValidacoesListaTests` | `DeveRetornar9ComoMaiorNumeroDaLista` | `Assert.Equal(9, 9)` comparava constantes e passaria com o código quebrado |
| `ValidacoesListaTests` | `DeveRetornarOitoNegativoComoMenorNumeroDaLista` | O assert ignorava o resultado do método |
| `ValidacoesStringTests` | `DeveRetornar6QuantidadeCaracteresDaPalavraMatrix` | Texto e valor esperado estavam errados (`"a"` e `0`) |
| `ValidacoesStringTests` | `DeveContemAPalavraQualquerNoTexto` | O retorno do método era descartado e o assert era `Assert.True(true)` |
| `ValidacoesStringTests` | `NaoDeveConterAPalavraTesteNoTexto` | `Assert.False(true)` sempre falhava |
| `ValidacoesStringTests` | `TextoDeveTerminarComAPalavraProcurado` | Faltava o `[Fact]` e o trecho procurado estava errado |

Os testes `DeveRemoverNumerosNegativosDeUmaLista` e `DeveConterONumero9NaLista` já vinham prontos e foram mantidos.

> Os testes oficiais de `RemoverNumerosNegativos` usam uma lista sem zero, então não distinguem `x > 0` de `x >= 0`. A versão avançada torna essa regra explícita e testada.

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
cd DesafioTestesUnitarios
dotnet test TestesUnitarios.Desafio.slnx -c Release   # 10 testes
dotnet run --project TestesUnitarios.Desafio.Console

# Versão avançada (.NET 10 + xUnit + FsCheck + Stryker)
cd ../melhorando-repos
dotnet build ValidacoesQualidade.slnx -c Release -warnaserror
dotnet test ValidacoesQualidade.slnx -c Release      # falha se a cobertura cair abaixo de 95%
dotnet tool restore
dotnet tool run dotnet-stryker                        # falha se o escore de mutação cair abaixo de 80%
```
