using NETProjects.Models;

namespace NETProjects.Examples
{
    // Creating an object from the Pessoa class and calling one of its methods.
    public static class PessoaUsageExample
    {
        public static void Run()
        {
            Pessoa pessoa1 = new Pessoa();

            pessoa1.Name = "Natanael";
            pessoa1.Age = 30;
            pessoa1.Apresentar();
        }
    }
}
