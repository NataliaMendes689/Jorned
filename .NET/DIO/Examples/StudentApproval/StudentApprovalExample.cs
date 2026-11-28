namespace NETProjects.Examples
{
    // The AND operator (&&) with a comparison.
    public static class StudentApprovalExample
    {
        public static void Run()
        {
            bool itHasMinimalPresence = true;
            double average = 7.5;

            if (itHasMinimalPresence && average >= 7.0)
            {
                Console.WriteLine("The student has met the minimum presence requirement and has a passing average.");
            }
            else
            {
                Console.WriteLine("The student does not meet the requirements.");
            }
        }
    }
}
