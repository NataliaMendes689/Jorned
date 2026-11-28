namespace NETProjects.Examples
{
    // Second version: the same check inside a loop, with a switch and input validation.
    public static class VowelCheckerLoopExample
    {
        public static void Run()
        {
            while (true)
            {
                Console.Write("Type a letter (or press Enter to exit): ");
                string letter = Console.ReadLine() ?? "";
                letter = letter.ToLower();

                if (letter == "")
                {
                    Console.WriteLine("Bye!");
                    break;
                }

                bool isValidLetter = letter.Length == 1 && char.IsLetter(letter[0]);

                if (!isValidLetter)
                {
                    Console.WriteLine("Please enter a valid letter.");
                    continue;
                }

                switch (letter)
                {
                    case "a":
                    case "e":
                    case "i":
                    case "o":
                    case "u":
                        Console.WriteLine("The letter is a vowel.");
                        break;
                    default:
                        Console.WriteLine("The letter is a consonant.");
                        break;
                }
            }
        }
    }
}
