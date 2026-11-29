using ParkingSystem.Domain;

namespace ParkingSystem.Application;

public sealed record OccupancyReport(
    int Capacity,
    int OccupiedSpots,
    int AvailableSpots,
    decimal OccupancyPercentage);

public sealed record RevenueSummary(
    int CompletedSessions,
    decimal TotalRevenue,
    decimal AverageTicket);

public sealed class ParkingLotService
{
    public int Capacity { get; }

    private readonly IPricingStrategy pricingStrategy;
    private readonly IParkingRepository repository;
    private readonly TimeProvider timeProvider;

    public ParkingLotService(
        int capacity,
        IPricingStrategy pricingStrategy,
        IParkingRepository repository,
        TimeProvider? timeProvider = null)
    {
        if (capacity <= 0)
        {
            throw new ArgumentOutOfRangeException(nameof(capacity), "Capacidade deve ser maior que zero.");
        }

        Capacity = capacity;
        this.pricingStrategy = pricingStrategy ?? throw new ArgumentNullException(nameof(pricingStrategy));
        this.repository = repository ?? throw new ArgumentNullException(nameof(repository));
        this.timeProvider = timeProvider ?? TimeProvider.System;
    }

    public ParkingTicket CheckIn(LicensePlate plate, VehicleType vehicleType = VehicleType.Car)
    {
        if (repository.FindActiveByPlate(plate) is not null)
        {
            throw new VehicleAlreadyParkedException(plate);
        }

        IReadOnlyCollection<ParkingTicket> active = repository.GetAllActive();
        if (active.Count >= Capacity)
        {
            throw new ParkingFullException(Capacity);
        }

        HashSet<int> occupiedSpots = active.Select(t => t.SpotNumber).ToHashSet();
        int freeSpot = Enumerable.Range(1, Capacity).First(spot => !occupiedSpots.Contains(spot));

        var ticket = new ParkingTicket(
            Guid.NewGuid(),
            plate,
            vehicleType,
            freeSpot,
            timeProvider.GetUtcNow());

        repository.SaveActive(ticket);
        return ticket;
    }

    public ParkingReceipt CheckOut(LicensePlate plate)
    {
        ParkingTicket ticket = repository.FindActiveByPlate(plate)
            ?? throw new VehicleNotFoundException(plate);

        DateTimeOffset exitAt = timeProvider.GetUtcNow();
        TimeSpan duration = exitAt >= ticket.EntryAt ? exitAt - ticket.EntryAt : TimeSpan.Zero;
        return FinalizeCheckOut(ticket, exitAt, duration);
    }

    public ParkingReceipt CheckOutWithExplicitHours(LicensePlate plate, int hours)
    {
        if (hours < 0)
        {
            throw new ArgumentOutOfRangeException(nameof(hours), "Quantidade de horas nao pode ser negativa.");
        }

        ParkingTicket ticket = repository.FindActiveByPlate(plate)
            ?? throw new VehicleNotFoundException(plate);

        TimeSpan duration = TimeSpan.FromHours(hours);
        DateTimeOffset exitAt = ticket.EntryAt.Add(duration);
        return FinalizeCheckOut(ticket, exitAt, duration);
    }

    public ParkingTicket? FindActiveTicket(LicensePlate plate) =>
        repository.FindActiveByPlate(plate);

    public IReadOnlyCollection<ParkingTicket> ListActiveTickets() =>
        repository.GetAllActive();

    public OccupancyReport GetOccupancyReport()
    {
        int occupied = repository.GetAllActive().Count;
        int available = Math.Max(0, Capacity - occupied);
        decimal percentage = decimal.Round((occupied * 100m) / Capacity, 2, MidpointRounding.ToEven);
        return new OccupancyReport(Capacity, occupied, available, percentage);
    }

    public RevenueSummary GetRevenueSummary()
    {
        IReadOnlyCollection<ParkingReceipt> receipts = repository.GetAllReceipts();
        if (receipts.Count == 0)
        {
            return new RevenueSummary(0, 0.00m, 0.00m);
        }

        decimal total = receipts.Sum(r => r.TotalCharged);
        decimal average = decimal.Round(total / receipts.Count, 2, MidpointRounding.ToEven);
        return new RevenueSummary(receipts.Count, total, average);
    }

    private ParkingReceipt FinalizeCheckOut(ParkingTicket ticket, DateTimeOffset exitAt, TimeSpan duration)
    {
        decimal totalCharged = pricingStrategy.CalculateTotal(duration, ticket.VehicleType);
        var receipt = new ParkingReceipt(
            ticket.TicketId,
            ticket.Plate,
            ticket.VehicleType,
            ticket.SpotNumber,
            ticket.EntryAt,
            exitAt,
            duration,
            totalCharged);

        repository.RemoveActive(ticket.Plate);
        repository.AddReceipt(receipt);
        return receipt;
    }
}
