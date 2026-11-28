namespace NETProjects.Examples
{
    // Working with DateTime and custom format strings.
    public static class DateTimeFormattingExample
    {
        public static void Run()
        {
            DateTime currentDate = DateTime.Now.AddDays(5);
            Console.WriteLine($"Current date and time: {currentDate.ToString("dd/MM/yyyy HH:mm")}");
        }
    }
}
