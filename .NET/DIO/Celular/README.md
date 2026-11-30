# Sistema de Celulares (.NET / C#) — DIO Trilha .NET POO

![Celular .NET](../../../docs/capas/17-celular-dotnet.png)

Implementação do desafio de projeto **Modelando um Sistema de Celulares com POO** da Formação .NET Developer (DIO), baseado em [`digitalinnovationone/trilha-net-poo-desafio`](https://github.com/digitalinnovationone/trilha-net-poo-desafio).

## Estrutura

- [`DesafioPOO/`](DesafioPOO/) — **Primeira entrega (fiel ao desafio oficial):** classe abstrata `Smartphone` (`Numero`, `Modelo`, `IMEI`, `Memoria`, `Ligar()`, `ReceberLigacao()` e `InstalarAplicativo(string)` abstrato) e as subclasses `Nokia` (Google Play) e `Iphone` (App Store), com chamadas polimórficas no `Program.cs`.
- [`melhorando-repos/`](melhorando-repos/) — **Evolução profissional em .NET 10:** arquitetura em camadas (`Domain`, `Application`, `CLI`), `Imei` validado por Luhn e `PhoneNumber` como value objects, template method para instalação de aplicativos, `IAppStore` por plataforma (capacidade, duplicidade, SO suportado), máquina de estados da chamada (`Idle -> Ringing -> InCall -> Idle`), terceira marca (`Samsung`) sem alterar o código existente, persistência em memória e JSON, `TimeProvider` injetável, compilação `-warnaserror` e 38 testes automatizados com **xUnit**.

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
dotnet run --project DesafioPOO/DesafioPOO.csproj

# Versão avançada (.NET 10 + xUnit)
dotnet build melhorando-repos/PhoneFleet.slnx -c Release -warnaserror
dotnet test melhorando-repos/PhoneFleet.slnx -c Release --no-build
dotnet run --project melhorando-repos/src/PhoneFleet.Cli/PhoneFleet.Cli.csproj
```
