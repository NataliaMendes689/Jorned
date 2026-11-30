# Sistema de Celulares (.NET / C#) — DIO Trilha .NET POO

Implementação do desafio de projeto **Modelando um Sistema de Celulares com POO** da Formação .NET Developer (DIO), baseado em [`digitalinnovationone/trilha-net-poo-desafio`](https://github.com/digitalinnovationone/trilha-net-poo-desafio).

## Estrutura

- [`DesafioPOO/`](DesafioPOO/) — **Primeira entrega (fiel ao desafio oficial):** classe abstrata `Smartphone` (`Numero`, `Modelo`, `IMEI`, `Memoria`, `Ligar()`, `ReceberLigacao()` e `InstalarAplicativo(string)` abstrato) e as subclasses `Nokia` (Google Play) e `Iphone` (App Store), com chamadas polimórficas no `Program.cs`.

## Como executar

```powershell
dotnet run --project DesafioPOO/DesafioPOO.csproj
```
