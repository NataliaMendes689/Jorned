using System.Text.Json;
using ParkingSystem.Domain;

namespace ParkingSystem.Application;

public sealed class JsonParkingRepository : IParkingRepository
{
    private sealed record PersistedTicket(
        Guid TicketId,
        string Plate,
        VehicleType VehicleType,
        int SpotNumber,
        DateTimeOffset EntryAt);

    private sealed record PersistedReceipt(
        Guid TicketId,
        string Plate,
        VehicleType VehicleType,
        int SpotNumber,
        DateTimeOffset EntryAt,
        DateTimeOffset ExitAt,
        TimeSpan Duration,
        decimal TotalCharged);

    private sealed record ParkingStateFile(
        List<PersistedTicket> ActiveTickets,
        List<PersistedReceipt> Receipts);

    private static readonly JsonSerializerOptions JsonOptions = new()
    {
        WriteIndented = true
    };

    private readonly string filePath;
    private readonly Dictionary<string, ParkingTicket> activeTickets = new(StringComparer.Ordinal);
    private readonly List<ParkingReceipt> receipts = [];

    public JsonParkingRepository(string filePath)
    {
        if (string.IsNullOrWhiteSpace(filePath))
        {
            throw new ArgumentException("Caminho do arquivo JSON obrigatorio.", nameof(filePath));
        }

        this.filePath = filePath;
        LoadFromDisk();
    }

    public ParkingTicket? FindActiveByPlate(LicensePlate plate) =>
        activeTickets.GetValueOrDefault(plate.Value);

    public IReadOnlyCollection<ParkingTicket> GetAllActive() =>
        activeTickets.Values.OrderBy(t => t.SpotNumber).ToArray();

    public void SaveActive(ParkingTicket ticket)
    {
        activeTickets[ticket.Plate.Value] = ticket;
        PersistToDisk();
    }

    public bool RemoveActive(LicensePlate plate)
    {
        bool removed = activeTickets.Remove(plate.Value);
        if (removed)
        {
            PersistToDisk();
        }
        return removed;
    }

    public void AddReceipt(ParkingReceipt receipt)
    {
        receipts.Add(receipt);
        PersistToDisk();
    }

    public IReadOnlyCollection<ParkingReceipt> GetAllReceipts() =>
        receipts.ToArray();

    private void LoadFromDisk()
    {
        if (!File.Exists(filePath))
        {
            return;
        }

        string content = File.ReadAllText(filePath);
        if (string.IsNullOrWhiteSpace(content))
        {
            return;
        }

        ParkingStateFile? state = JsonSerializer.Deserialize<ParkingStateFile>(content, JsonOptions);
        if (state is null)
        {
            return;
        }

        foreach (PersistedTicket dto in state.ActiveTickets)
        {
            LicensePlate plate = LicensePlate.Parse(dto.Plate);
            activeTickets[plate.Value] = new ParkingTicket(
                dto.TicketId, plate, dto.VehicleType, dto.SpotNumber, dto.EntryAt);
        }

        foreach (PersistedReceipt dto in state.Receipts)
        {
            receipts.Add(new ParkingReceipt(
                dto.TicketId,
                LicensePlate.Parse(dto.Plate),
                dto.VehicleType,
                dto.SpotNumber,
                dto.EntryAt,
                dto.ExitAt,
                dto.Duration,
                dto.TotalCharged));
        }
    }

    private void PersistToDisk()
    {
        string? directory = Path.GetDirectoryName(filePath);
        if (!string.IsNullOrWhiteSpace(directory))
        {
            Directory.CreateDirectory(directory);
        }

        var state = new ParkingStateFile(
            activeTickets.Values
                .OrderBy(t => t.SpotNumber)
                .Select(t => new PersistedTicket(t.TicketId, t.Plate.Value, t.VehicleType, t.SpotNumber, t.EntryAt))
                .ToList(),
            receipts
                .Select(r => new PersistedReceipt(
                    r.TicketId, r.Plate.Value, r.VehicleType, r.SpotNumber,
                    r.EntryAt, r.ExitAt, r.Duration, r.TotalCharged))
                .ToList());

        File.WriteAllText(filePath, JsonSerializer.Serialize(state, JsonOptions));
    }
}
