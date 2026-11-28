namespace NETProjects.Examples
{
    // Arithmetic operators and the compound assignment shortcuts (+=, -=).
    public static class ArithmeticOperatorsExample
    {
        public static void Run()
        {
            int a = 10;
            int b = 20;

            int c = a + b;
            Console.WriteLine($"a + b = {c}");

            c = c + 5;
            Console.WriteLine($"After c = c + 5: {c}");

            c -= 2;
            Console.WriteLine($"After c -= 2: {c}");
        }
    }
}
