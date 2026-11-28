using NETProjects.Models;
using NETProjects.Examples;

// Earlier study examples now live in Examples/<name>/.
// To run one, comment out the calculator below and uncomment a line here:
//
// VariableTypesExample.Run();
// ArithmeticOperatorsExample.Run();
// IncrementDecrementExample.Run();
// DateTimeFormattingExample.Run();
// CastingAndToStringExample.Run();
// NumericConversionExample.Run();
// TryParseConversionExample.Run();
// StockSaleExample.Run();
// RideDecisionExample.Run();
// StudentApprovalExample.Run();
// EntryAuthorizationExample.Run();
// VowelCheckerIfExample.Run();
// VowelCheckerLoopExample.Run();
// PessoaUsageExample.Run();
// CalculatorDirectCallsExample.Run();

Calculator calculator = new Calculator();

while (true)
{
    Console.WriteLine();
    Console.WriteLine("===== CALCULATOR =====");
    Console.WriteLine("1 - Sum");
    Console.WriteLine("2 - Subtract");
    Console.WriteLine("3 - Multiply");
    Console.WriteLine("4 - Divide");
    Console.WriteLine("5 - Power");
    Console.WriteLine("6 - Sine");
    Console.WriteLine("7 - Cosine");
    Console.WriteLine("8 - Tangent");
    Console.WriteLine("9 - Square Root");
    Console.WriteLine("0 - Exit");
    Console.Write("Choose an option: ");

    if (!int.TryParse(Console.ReadLine(), out int option) || option < 0 || option > 9)
    {
        Console.WriteLine("Invalid option. Please try again.");
        continue;
    }

    if (option == 0)
    {
        Console.WriteLine("Bye!");
        break;
    }

    // Options 6, 7 and 8 take a single angle instead of two numbers.
    if (option >= 6 && option <= 8)
    {
        Console.Write("Enter the angle in degrees: ");

        if (!double.TryParse(Console.ReadLine(), out double angle))
        {
            Console.WriteLine("Invalid angle. Please try again.");
            continue;
        }

        switch (option)
        {
            case 6: calculator.Sine(angle); break;
            case 7: calculator.Cosine(angle); break;
            case 8: calculator.Tangent(angle); break;
        }

        continue;
    }

    if (option == 9)
    {
        Console.Write("Enter the number to find the square root: ");

        if (!double.TryParse(Console.ReadLine(), out double number))
        {
            Console.WriteLine("Invalid number. Please try again.");
            continue;
        }

        calculator.SquareRoot(number);
        continue;
    }

    Console.Write("Enter the first number: ");
    bool firstIsValid = double.TryParse(Console.ReadLine(), out double firstNumber);

    Console.Write("Enter the second number: ");
    bool secondIsValid = double.TryParse(Console.ReadLine(), out double secondNumber);

    if (!firstIsValid || !secondIsValid)
    {
        Console.WriteLine("Invalid number. Please try again.");
        continue;
    }

    switch (option)
    {
        case 1: calculator.Sum(firstNumber, secondNumber); break;
        case 2: calculator.Subtract(firstNumber, secondNumber); break;
        case 3: calculator.Multiply(firstNumber, secondNumber); break;
        case 4: calculator.Divide(firstNumber, secondNumber); break;
        case 5: calculator.Power(firstNumber, secondNumber); break;
    }
}
