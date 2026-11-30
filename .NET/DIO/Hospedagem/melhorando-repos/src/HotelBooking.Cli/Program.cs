using System.Globalization;
using System.Text;
using HotelBooking.Application;
using HotelBooking.Domain;

Console.OutputEncoding = Encoding.UTF8;

static decimal ReadPositiveDecimal(string prompt, decimal defaultValue)
{
    Console.Write($"{prompt} (Enter para R$ {defaultValue:F2}): ");
    string? input = Console.ReadLine();
    if (string.IsNullOrWhiteSpace(input))
    {
        return defaultValue;
    }

    if (decimal.TryParse(input, CultureInfo.InvariantCulture, out decimal parsed) && parsed > 0)
    {
        return parsed;
    }

    if (decimal.TryParse(input, out decimal localParsed) && localParsed > 0)
    {
        return localParsed;
    }

    Console.WriteLine($"Valor invalido; usando padrao R$ {defaultValue:F2}.");
    return defaultValue;
}

static int ReadPositiveInt(string prompt, int defaultValue)
{
    Console.Write($"{prompt} (Enter para {defaultValue}): ");
    string? input = Console.ReadLine();
    if (string.IsNullOrWhiteSpace(input))
    {
        return defaultValue;
    }

    if (int.TryParse(input, out int parsed) && parsed > 0)
    {
        return parsed;
    }

    Console.WriteLine($"Valor invalido; usando padrao {defaultValue}.");
    return defaultValue;
}

static SuiteCategory ReadSuiteCategory()
{
    Console.WriteLine("Categoria: [1] Standard  [2] Executive  [3] Premium  [4] Presidential");
    Console.Write("Escolha (padrao 3): ");
    return Console.ReadLine()?.Trim() switch
    {
        "1" => SuiteCategory.Standard,
        "2" => SuiteCategory.Executive,
        "4" => SuiteCategory.Presidential,
        _ => SuiteCategory.Premium
    };
}

static DateOnly ReadDate(string prompt, DateOnly defaultValue)
{
    Console.Write($"{prompt} [yyyy-MM-dd] (Enter para {defaultValue:yyyy-MM-dd}): ");
    string? input = Console.ReadLine();
    if (string.IsNullOrWhiteSpace(input))
    {
        return defaultValue;
    }

    if (DateOnly.TryParseExact(input.Trim(), "yyyy-MM-dd", CultureInfo.InvariantCulture, DateTimeStyles.None, out DateOnly parsed))
    {
        return parsed;
    }

    throw new FormatException("Data invalida. Use o formato yyyy-MM-dd.");
}

static List<Guest> ReadGuests()
{
    int count = ReadPositiveInt("Quantidade de hospedes", 1);
    var guests = new List<Guest>(count);

    for (int i = 1; i <= count; i++)
    {
        Console.Write($"Nome do hospede {i}: ");
        string firstName = Console.ReadLine() ?? string.Empty;
        Console.Write($"Sobrenome do hospede {i}: ");
        string lastName = Console.ReadLine() ?? string.Empty;
        Console.Write($"CPF ou Passaporte do hospede {i}: ");
        GuestDocument document = GuestDocument.Parse(Console.ReadLine() ?? string.Empty);

        guests.Add(new Guest(firstName, lastName, document));
    }

    return guests;
}

static void SeedInitialSuitesIfEmpty(HotelReservationService service)
{
    if (service.ListSuites().Count > 0)
    {
        return;
    }

    service.RegisterSuite("S101", SuiteCategory.Standard, capacity: 2, dailyRate: 220.00m);
    service.RegisterSuite("E201", SuiteCategory.Executive, capacity: 3, dailyRate: 340.00m);
    service.RegisterSuite("P301", SuiteCategory.Premium, capacity: 4, dailyRate: 520.00m);
}

var pricing = new StandardHotelPricingPolicy(
    longStayThresholdDays: 10,
    longStayDiscountRate: 0.10m,
    extendedStayThresholdDays: 20,
    extendedStayDiscountRate: 0.15m,
    weekendSurchargeRate: 0.00m);

var repository = new JsonHotelRepository("hotel-data.json");
var service = new HotelReservationService(pricing, repository);
SeedInitialSuitesIfEmpty(service);

Console.WriteLine("=== Sistema Profissional de Hospedagem (.NET 10) ===");

bool running = true;
while (running)
{
    Console.WriteLine();
    Console.WriteLine("1 - Cadastrar nova suite");
    Console.WriteLine("2 - Consultar suites disponiveis por periodo e hospedes");
    Console.WriteLine("3 - Criar reserva");
    Console.WriteLine("4 - Realizar check-in");
    Console.WriteLine("5 - Realizar check-out");
    Console.WriteLine("6 - Cancelar reserva");
    Console.WriteLine("7 - Listar reservas");
    Console.WriteLine("8 - Relatorio de ocupacao e faturamento");
    Console.WriteLine("0 - Encerrar");
    Console.Write("Opcao: ");

    try
    {
        switch (Console.ReadLine()?.Trim())
        {
            case "1":
                Console.Write("Codigo da suite (ex: P302): ");
                string code = Console.ReadLine() ?? string.Empty;
                SuiteCategory category = ReadSuiteCategory();
                int capacity = ReadPositiveInt("Capacidade", 2);
                decimal rate = ReadPositiveDecimal("Valor da diaria", 300.00m);
                Suite created = service.RegisterSuite(code, category, capacity, rate);
                Console.WriteLine($"Suite {created.Code} ({created.Category}) cadastrada | Cap: {created.Capacity} | Diaria: R$ {created.DailyRate:F2}");
                break;

            case "2":
                DateOnly today = DateOnly.FromDateTime(DateTime.UtcNow);
                DateOnly checkInSearch = ReadDate("Check-in", today);
                DateOnly checkOutSearch = ReadDate("Check-out", checkInSearch.AddDays(3));
                int guestQty = ReadPositiveInt("Quantidade de hospedes", 2);
                IReadOnlyCollection<Suite> available = service.ListAvailableSuites(
                    new StayPeriod(checkInSearch, checkOutSearch),
                    guestQty);

                if (available.Count == 0)
                {
                    Console.WriteLine("Nenhuma suite disponivel para o periodo e capacidade informados.");
                }
                else
                {
                    foreach (Suite s in available)
                    {
                        Console.WriteLine($"Suite {s.Code} | {s.Category} | Capacidade: {s.Capacity} | Diaria: R$ {s.DailyRate:F2}");
                    }
                }
                break;

            case "3":
                Console.Write("Codigo da suite (ex: P301): ");
                string suiteCode = Console.ReadLine() ?? string.Empty;
                DateOnly baseDate = DateOnly.FromDateTime(DateTime.UtcNow);
                DateOnly checkIn = ReadDate("Check-in", baseDate);
                DateOnly checkOut = ReadDate("Check-out", checkIn.AddDays(10));
                List<Guest> guests = ReadGuests();
                Reservation reservation = service.CreateReservation(
                    suiteCode,
                    guests,
                    new StayPeriod(checkIn, checkOut));

                Console.WriteLine(
                    $"Reserva {reservation.ReservationId} confirmada! Suite {reservation.SuiteCode} | " +
                    $"{reservation.Pricing.Nights} diaria(s) | Desconto: {reservation.Pricing.DiscountRate:P0} | " +
                    $"Total: R$ {reservation.Pricing.NetTotal:F2}");
                break;

            case "4":
                Console.Write("ID da reserva para check-in: ");
                Guid checkInId = Guid.Parse(Console.ReadLine() ?? string.Empty);
                Reservation checkedIn = service.CheckIn(checkInId);
                Console.WriteLine($"Check-in concluido para reserva {checkedIn.ReservationId} (Suite {checkedIn.SuiteCode}).");
                break;

            case "5":
                Console.Write("ID da reserva para check-out: ");
                Guid checkOutId = Guid.Parse(Console.ReadLine() ?? string.Empty);
                Reservation checkedOut = service.CheckOut(checkOutId);
                Console.WriteLine($"Check-out concluido | Total cobrado: R$ {checkedOut.Pricing.NetTotal:F2}");
                break;

            case "6":
                Console.Write("ID da reserva para cancelar: ");
                Guid cancelId = Guid.Parse(Console.ReadLine() ?? string.Empty);
                Reservation cancelled = service.CancelReservation(cancelId);
                Console.WriteLine($"Reserva {cancelled.ReservationId} cancelada.");
                break;

            case "7":
                IReadOnlyCollection<Reservation> list = service.ListReservations();
                if (list.Count == 0)
                {
                    Console.WriteLine("Nenhuma reserva cadastrada.");
                }
                else
                {
                    foreach (Reservation item in list)
                    {
                        Console.WriteLine(
                            $"{item.ReservationId} | Suite {item.SuiteCode} | {item.Period.CheckIn:yyyy-MM-dd} -> {item.Period.CheckOut:yyyy-MM-dd} | " +
                            $"Hospedes: {item.GuestCount} | Status: {item.Status} | Total: R$ {item.Pricing.NetTotal:F2}");
                    }
                }
                break;

            case "8":
                HotelOccupancyReport occupancy = service.GetOccupancyReport();
                HotelRevenueSummary revenue = service.GetRevenueSummary();
                Console.WriteLine(
                    $"Ocupacao hoje: {occupancy.OccupiedSuites}/{occupancy.TotalSuites} suites ({occupancy.OccupancyPercentage}%) | " +
                    $"Reservas ativas: {occupancy.ActiveReservations} | Hospedes atuais: {occupancy.TotalCurrentGuests}");
                Console.WriteLine(
                    $"Reservas: {revenue.TotalBookings} total ({revenue.CheckedOutBookings} finalizadas, {revenue.CancelledBookings} canceladas) | " +
                    $"Realizado: R$ {revenue.RealizedRevenue:F2} | Projetado+Realizado: R$ {revenue.ProjectedAndRealizedRevenue:F2}");
                break;

            case "0":
                running = false;
                break;

            default:
                Console.WriteLine("Opcao invalida.");
                break;
        }
    }
    catch (Exception ex) when (ex is FormatException or ArgumentException or InvalidOperationException or KeyNotFoundException)
    {
        Console.WriteLine($"Aviso: {ex.Message}");
    }
}
