using ParkingSystem.Application;
using ParkingSystem.Domain;

Console.OutputEncoding = System.Text.Encoding.UTF8;

static decimal ReadNonNegativeDecimal(string prompt, decimal defaultValue)
{
    Console.Write($"{prompt} (Enter para R$ {defaultValue:F2}): ");
    string? input = Console.ReadLine();
    if (string.IsNullOrWhiteSpace(input))
    {
        return defaultValue;
    }

    if (decimal.TryParse(input, out decimal parsed) && parsed >= 0)
    {
        return parsed;
    }

    Console.WriteLine($"Valor invalido; usando padrao R$ {defaultValue:F2}.");
    return defaultValue;
}

static VehicleType ReadVehicleType()
{
    Console.WriteLine("Tipo de veiculo: [1] Moto (0.7x)  [2] Carro (1.0x)  [3] Caminhonete/Caminhao (1.5x)");
    Console.Write("Escolha (padrao 2): ");
    return Console.ReadLine()?.Trim() switch
    {
        "1" => VehicleType.Motorcycle,
        "3" => VehicleType.Truck,
        _ => VehicleType.Car
    };
}

Console.WriteLine("=== Sistema Profissional de Estacionamento (.NET 10) ===");
decimal initialFee = ReadNonNegativeDecimal("Tarifa inicial", 5.00m);
decimal hourlyRate = ReadNonNegativeDecimal("Tarifa por hora", 3.00m);
var pricing = new StandardParkingPricingStrategy(initialFee, hourlyRate, gracePeriodMinutes: 15, dailyCap: 50.00m);
var repository = new JsonParkingRepository("parking-data.json");
var service = new ParkingLotService(capacity: 20, pricing, repository);

bool running = true;
while (running)
{
    Console.WriteLine();
    Console.WriteLine("1 - Registrar entrada (check-in)");
    Console.WriteLine("2 - Registrar saida (check-out por tempo decorrido)");
    Console.WriteLine("3 - Registrar saida com horas explicitas");
    Console.WriteLine("4 - Listar veiculos estacionados");
    Console.WriteLine("5 - Relatorio de ocupacao e faturamento");
    Console.WriteLine("0 - Encerrar");
    Console.Write("Opcao: ");

    try
    {
        switch (Console.ReadLine()?.Trim())
        {
            case "1":
                Console.Write("Placa (ABC-1234 ou ABC1D23): ");
                LicensePlate checkInPlate = LicensePlate.Parse(Console.ReadLine() ?? string.Empty);
                VehicleType type = ReadVehicleType();
                ParkingTicket ticket = service.CheckIn(checkInPlate, type);
                Console.WriteLine($"Entrada registrada! Vaga #{ticket.SpotNumber} | Placa {ticket.Plate.ToFormattedString()} ({ticket.FormatLabel()})");
                break;

            case "2":
                Console.Write("Placa para saida: ");
                LicensePlate exitPlate = LicensePlate.Parse(Console.ReadLine() ?? string.Empty);
                ParkingReceipt receipt = service.CheckOut(exitPlate);
                Console.WriteLine($"Saida concluida | Vaga #{receipt.SpotNumber} | Duracao: {receipt.Duration:hh\\:mm} | Total: R$ {receipt.TotalCharged:F2}");
                break;

            case "3":
                Console.Write("Placa para saida: ");
                LicensePlate manualPlate = LicensePlate.Parse(Console.ReadLine() ?? string.Empty);
                Console.Write("Quantidade de horas: ");
                if (!int.TryParse(Console.ReadLine(), out int hours) || hours < 0)
                {
                    Console.WriteLine("Quantidade de horas invalida.");
                    break;
                }
                ParkingReceipt manualReceipt = service.CheckOutWithExplicitHours(manualPlate, hours);
                Console.WriteLine($"Saida concluida | {hours}h | Total: R$ {manualReceipt.TotalCharged:F2}");
                break;

            case "4":
                IReadOnlyCollection<ParkingTicket> active = service.ListActiveTickets();
                if (active.Count == 0)
                {
                    Console.WriteLine("Patio vazio.");
                }
                else
                {
                    foreach (ParkingTicket item in active)
                    {
                        Console.WriteLine($"Vaga #{item.SpotNumber:D2} | {item.Plate.ToFormattedString()} | {item.VehicleType} | Entrada UTC: {item.EntryAt:HH:mm}");
                    }
                }
                break;

            case "5":
                OccupancyReport occupancy = service.GetOccupancyReport();
                RevenueSummary revenue = service.GetRevenueSummary();
                Console.WriteLine($"Ocupacao: {occupancy.OccupiedSpots}/{occupancy.Capacity} ({occupancy.OccupancyPercentage}%) | Vagas livres: {occupancy.AvailableSpots}");
                Console.WriteLine($"Faturamento: {revenue.CompletedSessions} saidas | Total: R$ {revenue.TotalRevenue:F2} | Ticket medio: R$ {revenue.AverageTicket:F2}");
                break;

            case "0":
                running = false;
                break;

            default:
                Console.WriteLine("Opcao invalida.");
                break;
        }
    }
    catch (Exception ex) when (ex is FormatException or InvalidOperationException or KeyNotFoundException or ArgumentOutOfRangeException)
    {
        Console.WriteLine($"Aviso: {ex.Message}");
    }
}

internal static class TicketDisplayExtensions
{
    public static string FormatLabel(this ParkingTicket ticket) => ticket.Plate.Format.ToString();
}
