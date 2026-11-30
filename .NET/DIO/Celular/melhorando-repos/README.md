# Frota de Celulares (.NET 10) — `melhorando-repos`

Evolução arquitetural da [primeira entrega](../DesafioPOO/) aplicando camadas (**Domain / Application / CLI**), tipagem forte, `Nullable=enable`, `TreatWarningsAsErrors=true`, persistência JSON e testes automatizados com **xUnit**.

```mermaid
flowchart LR
    CLI["PhoneFleet.Cli"] --> App["PhoneFleet.Application<br/>PhoneFleetService + Repositorios"]
    App --> Domain["PhoneFleet.Domain<br/>Smartphone, Imei, PhoneNumber, IAppStore, PhoneFactory"]
    Domain --> Nokia["Nokia"]
    Domain --> Iphone["Iphone"]
    Domain --> Samsung["Samsung"]
```

Máquina de estados da chamada:

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Ringing: Dial / ReceiveCall
    Ringing --> InCall: Answer
    Ringing --> Idle: HangUp (nao atendida)
    InCall --> Idle: HangUp (concluida)
```

## Evoluções aplicadas

| Primeira entrega (`DesafioPOO/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| IMEI e número como `string` livre | `Imei` (`readonly partial record struct`, `[GeneratedRegex]`, dígito verificador de **Luhn**) e `PhoneNumber` (DDD + 8/9 dígitos, normalização de `+55`) |
| `Ligar()` e `ReceberLigacao()` apenas imprimem texto | Máquina de estados `Idle -> Ringing -> InCall -> Idle` que rejeita transições inválidas, com histórico e duração via `TimeProvider` injetável |
| `InstalarAplicativo` abstrato, só imprime a mensagem | Template method `InstallApp` (loja, duplicidade, armazenamento) e `IAppStore` por plataforma (Google Play, App Store, Galaxy Store) com limite de pacote e SO suportado |
| Duas marcas fixas (Nokia, iPhone) | `PhoneFactory` com registro de marcas: **Samsung** entra sem alterar as classes existentes (aberto/fechado) |
| Sem erros de domínio | Exceções de domínio dedicadas (`InsufficientStorageException`, `UnsupportedPlatformException`, `InvalidCallTransitionException`...) |
| Sem persistência | `InMemoryPhoneRepository` e `JsonPhoneRepository` atrás de `IPhoneRepository` |
| Sem testes | 38 casos **xUnit** validados com `-warnaserror` |

## Como executar e testar

```powershell
dotnet build PhoneFleet.slnx -c Release -warnaserror
dotnet test PhoneFleet.slnx -c Release --no-build
dotnet run --project src/PhoneFleet.Cli/PhoneFleet.Cli.csproj
# opcional: persistir em JSON
dotnet run --project src/PhoneFleet.Cli/PhoneFleet.Cli.csproj -- phones-data.json
```
