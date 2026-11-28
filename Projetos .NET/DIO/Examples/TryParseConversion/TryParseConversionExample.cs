namespace NETProjects.Examples
{
    // int.TryParse converts without throwing: it reports success through the return value.
    public static class TryParseConversionExample
    {
        public static void Run()
        {
            string a = "-15";

            bool isValid = int.TryParse(a, out int b);

            Console.WriteLine($"TryParse succeeded? {isValid}");
            Console.WriteLine(b);
            Console.WriteLine("Conversion successfully completed!");
        }
    }
}
