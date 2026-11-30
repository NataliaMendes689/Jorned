# Sistema de Hospedagem (.NET / C#) — DIO Trilha .NET Explorando

![Hospedagem .NET](../../../docs/capas/14-hospedagem-dotnet.png)

Implementação do desafio de projeto **Construindo um Sistema de Hospedagem de um Hotel** da Formação .NET Developer (DIO), baseado em [`digitalinnovationone/trilha-net-explorando-desafio`](https://github.com/digitalinnovationone/trilha-net-explorando-desafio).

## Estrutura

- [`DesafioProjetoHospedagem/`](DesafioProjetoHospedagem/) — **Primeira entrega (fiel ao desafio oficial):** implementação das classes `Pessoa`, `Suite` e `Reserva`, validação de capacidade da suíte com lançamento de exceção, contagem de hóspedes em `ObterQuantidadeHospedes()` e cálculo em `CalcularValorDiaria()` com desconto de 10% para reservas com 10 dias ou mais.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução profissional em .NET 10:** arquitetura em camadas (`Domain`, `Application`, `CLI`), validação tipada de CPF/Passaporte (`GuestDocument`), modelagem de período (`StayPeriod`) com detecção de conflitos de reserva, política de tarifação com descontos progressivos (`IStayPricingPolicy`), máquina de estados (`Confirmed -> CheckedIn -> CheckedOut / Cancelled`), persistência em JSON, `TimeProvider` injetável, compilação `-warnaserror` e 24 testes automatizados com **xUnit**.

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
dotnet run --project DesafioProjetoHospedagem/DesafioProjetoHospedagem.csproj

# Versão avançada (.NET 10 + xUnit)
dotnet build melhorando-repos/HotelBooking.slnx -c Release -warnaserror
dotnet test melhorando-repos/HotelBooking.slnx -c Release --no-build
dotnet run --project melhorando-repos/src/HotelBooking.Cli/HotelBooking.Cli.csproj
```
