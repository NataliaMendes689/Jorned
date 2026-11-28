using NETProjects.Models;

namespace NETProjects.Examples
{
    // Calling every Calculator method directly, before the interactive menu existed.
    public static class CalculatorDirectCallsExample
    {
        public static void Run()
        {
            Calculator calculator = new Calculator();

            calculator.Sum(10, 5);
            calculator.Subtract(10, 5);
            calculator.Multiply(10, 5);
            calculator.Divide(10, 5);
            calculator.Power(2, 3);
            calculator.Sine(30);
            calculator.Cosine(60);
            calculator.Tangent(45);
            calculator.SquareRoot(25);
        }
    }
}
