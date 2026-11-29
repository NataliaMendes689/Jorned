using DesafioFundamentos.Models;

Console.OutputEncoding = System.Text.Encoding.UTF8;

static decimal LerValorMonetario(string prompt)
{
    while (true)
    {
        Console.WriteLine(prompt);
        if (decimal.TryParse(Console.ReadLine(), out decimal valor) && valor >= 0)
        {
            return valor;
        }
        Console.WriteLine("Valor inválido. Informe um número maior ou igual a zero.");
    }
}

Console.WriteLine("Seja bem vindo ao sistema de estacionamento!");
decimal precoInicial = LerValorMonetario("Digite o preço inicial:");
decimal precoPorHora = LerValorMonetario("Agora digite o preço por hora:");

Estacionamento es = new(precoInicial, precoPorHora);
bool exibirMenu = true;

while (exibirMenu)
{
    Console.WriteLine();
    Console.WriteLine("Digite a sua opção:");
    Console.WriteLine("1 - Cadastrar veículo");
    Console.WriteLine("2 - Remover veículo");
    Console.WriteLine("3 - Listar veículos");
    Console.WriteLine("4 - Encerrar");

    switch (Console.ReadLine())
    {
        case "1":
            es.AdicionarVeiculo();
            break;

        case "2":
            es.RemoverVeiculo();
            break;

        case "3":
            es.ListarVeiculos();
            break;

        case "4":
            exibirMenu = false;
            break;

        default:
            Console.WriteLine("Opção inválida");
            break;
    }

    if (exibirMenu)
    {
        Console.WriteLine("Pressione uma tecla para continuar");
        Console.ReadLine();
    }
}

Console.WriteLine("O programa se encerrou");
