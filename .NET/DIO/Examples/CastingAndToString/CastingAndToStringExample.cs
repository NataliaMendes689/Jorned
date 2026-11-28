namespace NETProjects.Examples
{
    // Converting a number to string, and what happens when Convert receives null.
    public static class CastingAndToStringExample
    {
        public static void Run()
        {
            int integer = 5;
            string a = integer.ToString();
            Console.WriteLine($"integer.ToString() = \"{a}\"");

            // Convert.ToInt32(null) does NOT throw: it returns 0.
            int fromNull = Convert.ToInt32(null);
            Console.WriteLine($"Convert.ToInt32(null) = {fromNull}");

            // int.Parse(null) DOES throw ArgumentNullException - that is the difference.
            // int broken = int.Parse(null);
        }
    }
}
