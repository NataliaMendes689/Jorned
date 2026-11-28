namespace NETProjects.Examples
{
    // Declaring the basic value types and formatting them for output.
    public static class VariableTypesExample
    {
        public static void Run()
        {
            string apresentation = "Olá seja bem-vindo!";
            int quantity = 1;
            double height = 1.77;
            decimal discount = 0.15m;
            bool condition = true;

            Console.WriteLine(apresentation);
            Console.WriteLine($"Value of variable 'quantity': {quantity}");
            Console.WriteLine($"Value of variable 'height': {height.ToString("0.00")}");
            Console.WriteLine($"Value of variable 'discount': {discount}");
            Console.WriteLine($"Value of variable 'condition': {condition}");
        }
    }
}
