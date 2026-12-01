# Validações com qualidade comprovada (.NET 10) — `melhorando-repos`

Evolução da [primeira entrega](../DesafioTestesUnitarios/). A pergunta deixa de ser "os testes passam?" e passa a ser "os testes pegariam um bug?". Para responder, o projeto combina testes de exemplo, testes de propriedade, cobertura exigida no build e teste de mutação.

```mermaid
flowchart LR
    Tests["Validacoes.Core.Tests<br/>xUnit + FsCheck"] --> Core["Validacoes.Core<br/>ListValidations, TextValidations"]
    Coverlet["coverlet.msbuild<br/>limite de 95% linhas e branches"] -.-> Tests
    Stryker["Stryker.NET<br/>limite de 80% de mutação"] -.-> Core
```

## Evoluções aplicadas

| Primeira entrega (`DesafioTestesUnitarios/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Métodos de instância que recebem `List<int>` | Funções puras estáticas que aceitam `IEnumerable<int>`, devolvem `IReadOnlyList<int>` e nunca alteram a lista recebida |
| Lista nula ou vazia gera erros genéricos do LINQ (`source`, "Sequence contains no elements") | `ArgumentNullException` com o nome do parâmetro público e `ArgumentException` com mensagem clara para lista vazia em `Max`/`Min` |
| `x * numero` pode estourar o `int` em silêncio | Multiplicação com `checked`, que lança `OverflowException` |
| Zero tratado de forma implícita | `RemoveNegatives` remove o zero (zero não é positivo) e `RemoveStrictlyNegatives` o preserva, ambos testados |
| `Contains`/`EndsWith` dependentes da cultura da máquina | Comparação ordinal por padrão, com `StringComparison` opcional, e `EndsWithWord` para palavra inteira |
| `texto.Length` conta unidades UTF-16 (`"👍🏽"` vale 4) | `CountCharacters` conta o que o leitor vê (grafemas via `StringInfo`): `"👍🏽"` vale 1 e `"é"` com acento combinante vale 1 |
| 10 testes de exemplo, alguns sem verificar o resultado | 63 testes: `Theory`/`InlineData`/`MemberData` e 9 propriedades FsCheck geradas com centenas de entradas aleatórias |
| Sem métrica de qualidade | **100%** de cobertura de linhas e branches (limite de 95% no build) e **100%** de escore de mutação (39 de 39 mutantes mortos, limite de 80%) |

## O que o teste de mutação revelou

Com 100% de cobertura, a primeira rodada do Stryker matou só 32 de 43 mutantes (74,42%). Cobertura mede o que rodou. Mutação mede o que foi de fato verificado.

| Mutante sobrevivente | Por que sobreviveu | Correção |
|---|---|---|
| Remoção dos `ThrowIfNull` | O LINQ e o `string.Contains` também lançam `ArgumentNullException`, e os testes só checavam o tipo | Os testes passaram a exigir o `ParamName` do contrato público |
| Mensagem de erro trocada por `""` | Nenhum teste lia a mensagem | Assert da mensagem |
| `boundary < 0` virando `<= 0` em `EndsWithWord` | Faltava o caso de uma letra colada antes da palavra | Casos `"xprocurado"` (falso) e `"-procurado"` (verdadeiro) |
| `current > best` virando `>=` em `Max`/`Min` | Mutante equivalente: com valores iguais o resultado não muda | Código reescrito com `Math.Max`/`Math.Min`, sem exclusões manuais no Stryker |

## Como executar e testar

```powershell
dotnet build ValidacoesQualidade.slnx -c Release -warnaserror
dotnet test ValidacoesQualidade.slnx -c Release      # 63 testes; falha abaixo de 95% de cobertura
dotnet tool restore
dotnet tool run dotnet-stryker                        # relatório HTML em StrykerOutput/
```
