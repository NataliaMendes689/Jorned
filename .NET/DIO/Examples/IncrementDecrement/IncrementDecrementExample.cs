namespace NETProjects.Examples
{
    // The ++ and -- operators.
    public static class IncrementDecrementExample
    {
        public static void Run()
        {
            int numberIncrement = 10;

            Console.WriteLine(numberIncrement);
            Console.WriteLine("Incrementing the number 10");
            numberIncrement++;
            Console.WriteLine($"The incremented number is: {numberIncrement}");

            int numberDecrement = 10;
            Console.WriteLine(numberDecrement);
            Console.WriteLine("Decrementing the number 10");
            numberDecrement--;
            Console.WriteLine($"The decremented number is: {numberDecrement}");
        }
    }
}
