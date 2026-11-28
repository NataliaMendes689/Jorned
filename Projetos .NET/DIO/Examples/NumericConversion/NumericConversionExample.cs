namespace NETProjects.Examples
{
    // Implicit widening (int -> double) versus narrowing that can overflow.
    public static class NumericConversionExample
    {
        public static void Run()
        {
            // Implicit conversion: int fits in a double, so no cast is needed.
            int a = int.MaxValue;
            double b = a;
            Console.WriteLine($"int.MaxValue as double: {b}");

            // The other way around does not fit, and Convert throws OverflowException.
            // double big = long.MaxValue;
            // int narrowed = Convert.ToInt32(big);
            // Console.WriteLine(narrowed);
        }
    }
}
