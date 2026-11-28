# Examples

Each folder holds one study example from the C# fundamentals course, extracted
from the commented-out code that used to pile up at the bottom of `Program.cs`.

Every example is a static class with a single `Run()` method, in the
`NETProjects.Examples` namespace. They share the project with `Models/`, so they
can use `Pessoa`, `Calculator` and anything else added there.

To run one, open `Program.cs` and uncomment its line in the list at the top
(and comment out the calculator loop, so it does not take over the console).

| Folder | Topic |
|--------|-------|
| `VariableTypes` | declaring string, int, double, decimal, bool and formatting output |
| `ArithmeticOperators` | `+`, `-` and the compound forms `+=`, `-=` |
| `IncrementDecrement` | the `++` and `--` operators |
| `DateTimeFormatting` | `DateTime.Now`, `AddDays` and custom format strings |
| `CastingAndToString` | `ToString()`, and `Convert.ToInt32(null)` versus `int.Parse(null)` |
| `NumericConversion` | implicit widening `int` -> `double`, and overflow going the other way |
| `TryParseConversion` | `int.TryParse` converting without throwing |
| `StockSale` | boolean logic driving an `if` / `else if` / `else` chain |
| `RideDecision` | the `&&` and `!` operators |
| `StudentApproval` | `&&` combined with a comparison |
| `EntryAuthorization` | the `||` operator |
| `VowelCheckerIf` | first version of the vowel checker, with a chain of `||` |
| `VowelCheckerLoop` | same check inside a loop, using `switch` and input validation |
| `PessoaUsage` | creating an object from `Models/Pessoa.cs` and calling its method |
| `CalculatorDirectCalls` | calling every `Models/Calculator.cs` method directly |

The interactive calculator menu itself stayed in `Program.cs`.
