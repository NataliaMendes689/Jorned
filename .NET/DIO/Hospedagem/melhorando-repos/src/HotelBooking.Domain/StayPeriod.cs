namespace HotelBooking.Domain;

public readonly record struct StayPeriod
{
    public DateOnly CheckIn { get; }
    public DateOnly CheckOut { get; }

    public int Nights => CheckOut.DayNumber - CheckIn.DayNumber;

    public StayPeriod(DateOnly checkIn, DateOnly checkOut)
    {
        if (checkOut <= checkIn)
        {
            throw new ArgumentException("A data de check-out deve ser posterior a data de check-in.", nameof(checkOut));
        }

        CheckIn = checkIn;
        CheckOut = checkOut;
    }

    public static StayPeriod FromDays(DateOnly checkIn, int days)
    {
        if (days <= 0)
        {
            throw new ArgumentOutOfRangeException(nameof(days), "A quantidade de diarias deve ser maior que zero.");
        }

        return new StayPeriod(checkIn, checkIn.AddDays(days));
    }

    public bool Overlaps(StayPeriod other) =>
        CheckIn < other.CheckOut && other.CheckIn < CheckOut;
}
