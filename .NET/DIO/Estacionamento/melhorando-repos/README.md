# Sistema de Estacionamento (.NET 10) — `melhorando-repos`

Evolução arquitetural da [primeira entrega](../DesafioFundamentos/) aplicando separação em camadas (**Domain / Application / CLI**), tipagem forte, `Nullable=enable`, `TreatWarningsAsErrors=true`, persistência JSON e testes automatizados com **xUnit**.

```mermaid
flowchart LR
    CLI["ParkingSystem.Cli"] --> App["ParkingSystem.Application<br/>ParkingLotService + Repositorios"]
    App --> Domain["ParkingSystem.Domain<br/>LicensePlate, IPricingStrategy, Ticket/Receipt"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioFundamentos/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Placas em `string` livre sem validação de padrão | `LicensePlate` (`readonly record struct` com `[GeneratedRegex]`) validando padrão **Mercosul** e **antigo** |
| Tarifa fixa sem tolerância, categoria ou teto | `IPricingStrategy` (`StandardParkingPricingStrategy`) com tolerância gratuita, arredondamento por hora, multiplicador por `VehicleType` e `DailyCap` |
| Apenas lista em memória volátil e sem vagas limitadas | Controle de capacidade, alocação automática da menor vaga livre, persistência em disco via `JsonParkingRepository` e injeção de `TimeProvider` |
| Sem testes automatizados | Suíte **xUnit** (`LicensePlateTests`, `PricingStrategyTests` e `ParkingLotServiceTests`) validada com `-warnaserror` |

## Como executar e testar

```powershell
dotnet build ParkingSystem.slnx -c Release -warnaserror
dotnet test ParkingSystem.slnx -c Release --no-build
dotnet run --project src/ParkingSystem.Cli/ParkingSystem.Cli.csproj
```
