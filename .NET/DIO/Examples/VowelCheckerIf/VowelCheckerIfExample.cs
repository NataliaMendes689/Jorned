namespace NETProjects.Examples
{
    // First version of the vowel checker: a chain of || comparisons.
    public static class VowelCheckerIfExample
    {
        public static void Run()
        {
            Console.Write("Type a letter: ");
            string letter = Console.ReadLine() ?? "";
            letter = letter.ToLower();

            if (letter == "a" ||
                letter == "e" ||
                letter == "i" ||
                letter == "o" ||
                letter == "u")
            {
                Console.WriteLine("The letter is a vowel.");
            }
            else
            {
                Console.WriteLine("The letter is a consonant.");
            }
        }
    }
}
