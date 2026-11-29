using ParkingSystem.Domain;

namespace ParkingSystem.Application;

public sealed class InMemoryParkingRepository : IParkingRepository
{
    private readonly Dictionary<string, ParkingTicket> activeTickets = new(StringComparer.Ordinal);
    private readonly List<ParkingReceipt> receipts = [];

    public ParkingTicket? FindActiveByPlate(LicensePlate plate) =>
        activeTickets.GetValueOrDefault(plate.Value);

    public IReadOnlyCollection<ParkingTicket> GetAllActive() =>
        activeTickets.Values.OrderBy(t => t.SpotNumber).ToArray();

    public void SaveActive(ParkingTicket ticket) =>
        activeTickets[ticket.Plate.Value] = ticket;

    public bool RemoveActive(LicensePlate plate) =>
        activeTickets.Remove(plate.Value);

    public void AddReceipt(ParkingReceipt receipt) =>
        receipts.Add(receipt);

    public IReadOnlyCollection<ParkingReceipt> GetAllReceipts() =>
        receipts.ToArray();
}
