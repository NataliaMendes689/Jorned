using System.Text;
using DesafioProjetoHospedagem.Models;

Console.OutputEncoding = Encoding.UTF8;

// Cenário oficial DIO (5 dias, sem desconto)
List<Pessoa> hospedes =
[
    new Pessoa(nome: "Hóspede 1"),
    new Pessoa(nome: "Hóspede 2")
];

Suite suite = new(tipoSuite: "Premium", capacidade: 2, valorDiaria: 30);

Reserva reservaCurta = new(diasReservados: 5);
reservaCurta.CadastrarSuite(suite);
reservaCurta.CadastrarHospedes(hospedes);

Console.WriteLine($"Hóspedes: {reservaCurta.ObterQuantidadeHospedes()}");
Console.WriteLine($"Valor diária (5 dias): R$ {reservaCurta.CalcularValorDiaria():F2}");

// Cenário com 10 dias (desconto de 10%)
Reserva reservaLonga = new(diasReservados: 10);
reservaLonga.CadastrarSuite(suite);
reservaLonga.CadastrarHospedes(hospedes);

Console.WriteLine($"Hóspedes: {reservaLonga.ObterQuantidadeHospedes()}");
Console.WriteLine($"Valor diária (10 dias com 10% de desconto): R$ {reservaLonga.CalcularValorDiaria():F2}");

// Cenário de validação de capacidade excedida
try
{
    List<Pessoa> excessoHospedes =
    [
        new Pessoa(nome: "Hóspede 1"),
        new Pessoa(nome: "Hóspede 2"),
        new Pessoa(nome: "Hóspede 3")
    ];

    Reserva reservaInvalida = new(diasReservados: 3);
    reservaInvalida.CadastrarSuite(suite);
    reservaInvalida.CadastrarHospedes(excessoHospedes);
}
catch (Exception ex)
{
    Console.WriteLine($"Validação esperada: {ex.Message}");
}
