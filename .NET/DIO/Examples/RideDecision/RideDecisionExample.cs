namespace NETProjects.Examples
{
    // The AND operator (&&) combined with the NOT operator (!).
    public static class RideDecisionExample
    {
        public static void Run()
        {
            bool rainy = true;
            bool itIsLate = false;

            if (rainy && !itIsLate)
            {
                Console.WriteLine("I’m going to ride!");
            }
            else
            {
                Console.WriteLine("I’ll ride another day!");
            }
        }
    }
}
