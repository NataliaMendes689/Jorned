namespace HotelBooking.Domain;

public sealed record Reservation(
    Guid ReservationId,
    string SuiteCode,
    SuiteCategory SuiteCategory,
    StayPeriod Period,
    IReadOnlyList<Guest> Guests,
    PricingBreakdown Pricing,
    ReservationStatus Status,
    DateTimeOffset CreatedAt,
    DateTimeOffset? CheckedInAt = null,
    DateTimeOffset? CheckedOutAt = null,
    DateTimeOffset? CancelledAt = null)
{
    public int GuestCount => Guests.Count;
}
