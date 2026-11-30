# Sistema de Hospedagem (.NET 10) — `melhorando-repos`

Evolução arquitetural da [primeira entrega](../DesafioProjetoHospedagem/) aplicando separação em camadas (**Domain / Application / CLI**), tipagem forte, `Nullable=enable`, `TreatWarningsAsErrors=true`, persistência JSON e testes automatizados com **xUnit**.

```mermaid
flowchart LR
    CLI["HotelBooking.Cli"] --> App["HotelBooking.Application<br/>HotelReservationService + Repositorios"]
    App --> Domain["HotelBooking.Domain<br/>GuestDocument, Suite, StayPeriod, IStayPricingPolicy"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioProjetoHospedagem/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| `Pessoa` apenas com `Nome` e `Sobrenome` em texto livre | `Guest` com `GuestDocument` (`readonly partial record struct` e `[GeneratedRegex]`) validando **CPF** (dígitos verificadores módulo 11) e **Passaporte** |
| Cálculo simples `DiasReservados * ValorDiaria` com desconto fixo de 10% para `>= 10` dias | `IStayPricingPolicy` (`StandardHotelPricingPolicy`) com faixa de 10% (`>= 10` diárias), faixa estendida de 15% (`>= 20` diárias) e adicional configurável de fim de semana |
| Reserva única em memória sem controle de datas ou conflito | `StayPeriod` (`DateOnly`), detecção de sobreposição de reservas ativas, máquina de estados (`Confirmed -> CheckedIn -> CheckedOut / Cancelled`), persistência JSON e `TimeProvider` injetável |
| Sem testes automatizados | Suíte **xUnit** (`GuestDocumentTests`, `StayPricingPolicyTests` e `HotelReservationServiceTests`) validada com `-warnaserror` |

## Como executar e testar

```powershell
dotnet build HotelBooking.slnx -c Release -warnaserror
dotnet test HotelBooking.slnx -c Release --no-build
dotnet run --project src/HotelBooking.Cli/HotelBooking.Cli.csproj
```
