namespace ParkingSystem.Domain;

public sealed record ParkingTicket(
    Guid TicketId,
    LicensePlate Plate,
    VehicleType VehicleType,
    int SpotNumber,
    DateTimeOffset EntryAt);

public sealed record ParkingReceipt(
    Guid TicketId,
    LicensePlate Plate,
    VehicleType VehicleType,
    int SpotNumber,
    DateTimeOffset EntryAt,
    DateTimeOffset ExitAt,
    TimeSpan Duration,
    decimal TotalCharged);
