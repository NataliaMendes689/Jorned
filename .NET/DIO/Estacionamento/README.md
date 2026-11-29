# Sistema de Estacionamento (.NET / C#) — DIO Trilha .NET Fundamentos

![Estacionamento .NET](../../../docs/capas/13-estacionamento-dotnet.png)

Implementação do desafio de projeto **Construindo um Sistema para um Estacionamento** da Formação .NET Developer (DIO), baseado em [`digitalinnovationone/trilha-net-fundamentos-desafio`](https://github.com/digitalinnovationone/trilha-net-fundamentos-desafio).

## Estrutura

- [`DesafioFundamentos/`](DesafioFundamentos/) — **Primeira entrega (fiel ao desafio oficial):** implementação completa de `AdicionarVeiculo`, `RemoverVeiculo`, `ListarVeiculos`, validação de entrada e menu interativo com cálculo `precoInicial + precoPorHora * horas`.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução profissional em .NET 10:** arquitetura em camadas (`Domain`, `Application`, `CLI`), validação tipada de placas Mercosul/antigo (`LicensePlate`), políticas configuráveis de tarifação (`IPricingStrategy` com tolerância, multiplicadores por tipo de veículo e teto diário), controle de vagas/capacidade, persistência em JSON, `TimeProvider` injetável, compilação `-warnaserror` e 17 testes automatizados com **xUnit**.

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
dotnet run --project DesafioFundamentos/DesafioFundamentos.csproj

# Versão avançada (.NET 10 + xUnit)
dotnet build melhorando-repos/ParkingSystem.slnx -c Release -warnaserror
dotnet test melhorando-repos/ParkingSystem.slnx -c Release --no-build
dotnet run --project melhorando-repos/src/ParkingSystem.Cli/ParkingSystem.Cli.csproj
```
