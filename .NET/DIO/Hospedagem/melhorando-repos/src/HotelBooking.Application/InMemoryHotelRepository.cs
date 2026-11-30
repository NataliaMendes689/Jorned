using HotelBooking.Domain;

namespace HotelBooking.Application;

public sealed class InMemoryHotelRepository : IHotelRepository
{
    private readonly Dictionary<string, Suite> suites = new(StringComparer.OrdinalIgnoreCase);
    private readonly Dictionary<Guid, Reservation> reservations = [];

    public void AddSuite(Suite suite)
    {
        ArgumentNullException.ThrowIfNull(suite);

        if (!suites.TryAdd(suite.Code, suite))
        {
            throw new DuplicateSuiteCodeException(suite.Code);
        }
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
    }

    public Reservation? FindReservationById(Guid reservationId) =>
        reservations.GetValueOrDefault(reservationId);

    public IReadOnlyCollection<Reservation> GetAllReservations() =>
        reservations.Values
            .OrderBy(r => r.Period.CheckIn)
            .ThenBy(r => r.CreatedAt)
            .ToArray();
}
