namespace DesafioFundamentos.Models;

public class Estacionamento
{
    private readonly decimal precoInicial;
    private readonly decimal precoPorHora;
    private readonly List<string> veiculos = [];

    public Estacionamento(decimal precoInicial, decimal precoPorHora)
    {
        this.precoInicial = precoInicial;
        this.precoPorHora = precoPorHora;
    }

    public void AdicionarVeiculo()
    {
        Console.WriteLine("Digite a placa do veículo para estacionar:");
        string? placaDigitada = Console.ReadLine();

        if (string.IsNullOrWhiteSpace(placaDigitada))
        {
            Console.WriteLine("Placa inválida. Tente novamente.");
            return;
        }

        string placaNormalizada = placaDigitada.Trim().ToUpperInvariant();
        if (veiculos.Any(v => string.Equals(v, placaNormalizada, StringComparison.OrdinalIgnoreCase)))
        {
            Console.WriteLine($"O veículo {placaNormalizada} já está estacionado.");
            return;
        }

        veiculos.Add(placaNormalizada);
        Console.WriteLine($"Veículo {placaNormalizada} cadastrado com sucesso.");
    }

    public void RemoverVeiculo()
    {
        Console.WriteLine("Digite a placa do veículo para remover:");
        string? placaDigitada = Console.ReadLine();

        if (string.IsNullOrWhiteSpace(placaDigitada))
        {
            Console.WriteLine("Placa inválida.");
            return;
        }

        string placa = placaDigitada.Trim().ToUpperInvariant();
        int index = veiculos.FindIndex(x => string.Equals(x, placa, StringComparison.OrdinalIgnoreCase));

        if (index >= 0)
        {
            Console.WriteLine("Digite a quantidade de horas que o veículo permaneceu estacionado:");
            if (!int.TryParse(Console.ReadLine(), out int horas) || horas < 0)
            {
                Console.WriteLine("Quantidade de horas inválida.");
                return;
            }

            decimal valorTotal = precoInicial + precoPorHora * horas;
            string placaRemovida = veiculos[index];
            veiculos.RemoveAt(index);

            Console.WriteLine($"O veículo {placaRemovida} foi removido e o preço total foi de: R$ {valorTotal:F2}");
        }
        else
        {
            Console.WriteLine("Desculpe, esse veículo não está estacionado aqui. Confira se digitou a placa corretamente");
        }
    }

    public void ListarVeiculos()
    {
        if (veiculos.Count > 0)
        {
            Console.WriteLine("Os veículos estacionados são:");
            foreach (string veiculo in veiculos)
            {
                Console.WriteLine($"- {veiculo}");
            }
        }
        else
        {
            Console.WriteLine("Não há veículos estacionados.");
        }
    }
}
