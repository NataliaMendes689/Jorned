namespace NETProjects.Examples
{
    // Combining boolean logic with an if / else if / else chain.
    public static class StockSaleExample
    {
        public static void Run()
        {
            int quantityInStock = 10;
            int quantityBuy = 30;
            bool isPossibleSale = quantityBuy > 0 && quantityInStock >= quantityBuy;

            Console.WriteLine($"Quantity in stock: {quantityInStock}");
            Console.WriteLine($"Quantity to buy: {quantityBuy}");
            Console.WriteLine($"Is possible Sale? {isPossibleSale}");

            if (quantityBuy == 0)
            {
                Console.WriteLine("The quantity to buy cannot be zero.");
            }
            else if (isPossibleSale)
            {
                Console.WriteLine("Successful purchase!");
            }
            else
            {
                Console.WriteLine("Insufficient stock to complete the purchase.");
            }
        }
    }
}
