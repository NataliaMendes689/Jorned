namespace HotelBooking.Domain;

public sealed record Suite
{
    public string Code { get; }
    public SuiteCategory Category { get; }
    public int Capacity { get; }
    public decimal DailyRate { get; }

    public Suite(string code, SuiteCategory category, int capacity, decimal dailyRate)
    {
        if (string.IsNullOrWhiteSpace(code))
        {
            throw new ArgumentException("Codigo da suite obrigatorio.", nameof(code));
        }

        if (capacity <= 0)
        {
            throw new ArgumentOutOfRangeException(nameof(capacity), "Capacidade da suite deve ser maior que zero.");
        }

        if (dailyRate <= 0)
        {
            throw new ArgumentOutOfRangeException(nameof(dailyRate), "Valor da diaria deve ser maior que zero.");
        }

        Code = code.Trim().ToUpperInvariant();
        Category = category;
        Capacity = capacity;
        DailyRate = decimal.Round(dailyRate, 2, MidpointRounding.ToEven);
    }
}
