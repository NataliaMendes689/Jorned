using System.Text.Json;
using HotelBooking.Domain;

namespace HotelBooking.Application;

public sealed class JsonHotelRepository : IHotelRepository
{
    private sealed record PersistedSuite(
        string Code,
        SuiteCategory Category,
        int Capacity,
        decimal DailyRate);

    private sealed record PersistedGuest(
        string FirstName,
        string LastName,
        string Document);

    private sealed record PersistedPricing(
        int Nights,
        decimal DailyRate,
        decimal GrossTotal,
        decimal DiscountRate,
        decimal DiscountAmount,
        decimal NetTotal);

    private sealed record PersistedReservation(
        Guid ReservationId,
        string SuiteCode,
        SuiteCategory SuiteCategory,
        DateOnly CheckIn,
        DateOnly CheckOut,
        List<PersistedGuest> Guests,
        PersistedPricing Pricing,
        ReservationStatus Status,
        DateTimeOffset CreatedAt,
        DateTimeOffset? CheckedInAt,
        DateTimeOffset? CheckedOutAt,
        DateTimeOffset? CancelledAt);

    private sealed record HotelStateFile(
        List<PersistedSuite> Suites,
        List<PersistedReservation> Reservations);

    private static readonly JsonSerializerOptions JsonOptions = new()
    {
        WriteIndented = true
    };

    private readonly string filePath;
    private readonly Dictionary<string, Suite> suites = new(StringComparer.OrdinalIgnoreCase);
    private readonly Dictionary<Guid, Reservation> reservations = [];

    public JsonHotelRepository(string filePath)
    {
        if (string.IsNullOrWhiteSpace(filePath))
        {
            throw new ArgumentException("Caminho do arquivo JSON obrigatorio.", nameof(filePath));
        }

        this.filePath = filePath;
        LoadFromDisk();
    }

    public void AddSuite(Suite suite)
    {
        ArgumentNullException.ThrowIfNull(suite);

        if (!suites.TryAdd(suite.Code, suite))
        {
            throw new DuplicateSuiteCodeException(suite.Code);
        }

        PersistToDisk();
    }

    public Suite? FindSuiteByCode(string suiteCode)
    {
        if (string.IsNullOrWhiteSpace(suiteCode))
        {
            return null;
        }

        return suites.GetValueOrDefault(suiteCode.Trim().ToUpperInvariant());
    }

    public IReadOnlyCollection<Suite> GetAllSuites() =>
        suites.Values.OrderBy(s => s.Code, StringComparer.Ordinal).ToArray();

    public void SaveReservation(Reservation reservation)
    {
        ArgumentNullException.ThrowIfNull(reservation);
        reservations[reservation.ReservationId] = reservation;
        PersistToDisk();
    }

    public Reservation? FindReservationById(Guid reservationId) =>
        reservations.GetValueOrDefault(reservationId);

    public IReadOnlyCollection<Reservation> GetAllReservations() =>
        reservations.Values
            .OrderBy(r => r.Period.CheckIn)
            .ThenBy(r => r.CreatedAt)
            .ToArray();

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

        HotelStateFile? state = JsonSerializer.Deserialize<HotelStateFile>(content, JsonOptions);
        if (state is null)
        {
            return;
        }

        foreach (PersistedSuite dto in state.Suites)
        {
            var suite = new Suite(dto.Code, dto.Category, dto.Capacity, dto.DailyRate);
            suites[suite.Code] = suite;
        }

        foreach (PersistedReservation dto in state.Reservations)
        {
            var guests = dto.Guests
                .Select(g => new Guest(g.FirstName, g.LastName, GuestDocument.Parse(g.Document)))
                .ToArray();

            var pricing = new PricingBreakdown(
                dto.Pricing.Nights,
                dto.Pricing.DailyRate,
                dto.Pricing.GrossTotal,
                dto.Pricing.DiscountRate,
                dto.Pricing.DiscountAmount,
                dto.Pricing.NetTotal);

            var reservation = new Reservation(
                dto.ReservationId,
                dto.SuiteCode,
                dto.SuiteCategory,
                new StayPeriod(dto.CheckIn, dto.CheckOut),
                guests,
                pricing,
                dto.Status,
                dto.CreatedAt,
                dto.CheckedInAt,
                dto.CheckedOutAt,
                dto.CancelledAt);

            reservations[reservation.ReservationId] = reservation;
        }
    }

    private void PersistToDisk()
    {
        string? directory = Path.GetDirectoryName(filePath);
        if (!string.IsNullOrWhiteSpace(directory))
        {
            Directory.CreateDirectory(directory);
        }

        var state = new HotelStateFile(
            suites.Values
                .OrderBy(s => s.Code, StringComparer.Ordinal)
                .Select(s => new PersistedSuite(s.Code, s.Category, s.Capacity, s.DailyRate))
                .ToList(),
            reservations.Values
                .OrderBy(r => r.Period.CheckIn)
                .ThenBy(r => r.CreatedAt)
                .Select(r => new PersistedReservation(
                    r.ReservationId,
                    r.SuiteCode,
                    r.SuiteCategory,
                    r.Period.CheckIn,
                    r.Period.CheckOut,
                    r.Guests
                        .Select(g => new PersistedGuest(g.FirstName, g.LastName, g.Document.Value))
                        .ToList(),
                    new PersistedPricing(
                        r.Pricing.Nights,
                        r.Pricing.DailyRate,
                        r.Pricing.GrossTotal,
                        r.Pricing.DiscountRate,
                        r.Pricing.DiscountAmount,
                        r.Pricing.NetTotal),
                    r.Status,
                    r.CreatedAt,
                    r.CheckedInAt,
                    r.CheckedOutAt,
                    r.CancelledAt))
                .ToList());

        File.WriteAllText(filePath, JsonSerializer.Serialize(state, JsonOptions));
    }
}
