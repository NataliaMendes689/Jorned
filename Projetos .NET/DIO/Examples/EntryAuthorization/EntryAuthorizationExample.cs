namespace NETProjects.Examples
{
    // The OR operator (||): one condition being true is enough.
    public static class EntryAuthorizationExample
    {
        public static void Run()
        {
            bool isPersonLegalAge = true;
            bool isHasAuthorizationPersonCharge = true;

            if (isPersonLegalAge || isHasAuthorizationPersonCharge)
            {
                Console.WriteLine("Entry authorized!");
            }
            else
            {
                Console.WriteLine("Entry not authorized!");
            }
        }
    }
}
