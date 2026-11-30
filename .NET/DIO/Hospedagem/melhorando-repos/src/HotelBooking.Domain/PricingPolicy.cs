namespace HotelBooking.Domain;

public sealed record PricingBreakdown(
    int Nights,
    decimal DailyRate,
    decimal GrossTotal,
    decimal DiscountRate,
    decimal DiscountAmount,
    decimal NetTotal);

public interface IStayPricingPolicy
{
    PricingBreakdown Calculate(Suite suite, StayPeriod period, int guestCount);
}

public sealed class StandardHotelPricingPolicy : IStayPricingPolicy
{
    public int LongStayThresholdDays { get; }
    public decimal LongStayDiscountRate { get; }
    public int ExtendedStayThresholdDays { get; }
    public decimal ExtendedStayDiscountRate { get; }
    public decimal WeekendSurchargeRate { get; }

    public StandardHotelPricingPolicy(
        int longStayThresholdDays = 10,
        decimal longStayDiscountRate = 0.10m,
        int extendedStayThresholdDays = 20,
        decimal extendedStayDiscountRate = 0.15m,
        decimal weekendSurchargeRate = 0.00m)
    {
        if (longStayThresholdDays <= 0)
        {
            throw new ArgumentOutOfRangeException(nameof(longStayThresholdDays), "Limite de longa estadia deve ser positivo.");
        }

        if (extendedStayThresholdDays < longStayThresholdDays)
        {
            throw new ArgumentOutOfRangeException(
                nameof(extendedStayThresholdDays),
                "Limite de estadia estendida nao pode ser menor que o de longa estadia.");
        }

        if (longStayDiscountRate is < 0 or >= 1)
        {
            throw new ArgumentOutOfRangeException(nameof(longStayDiscountRate), "Desconto deve estar entre 0 e 1.");
        }

        if (extendedStayDiscountRate < longStayDiscountRate || extendedStayDiscountRate >= 1)
        {
            throw new ArgumentOutOfRangeException(
                nameof(extendedStayDiscountRate),
                "Desconto estendido deve ser >= desconto padrao e menor que 1.");
        }

        if (weekendSurchargeRate < 0)
        {
            throw new ArgumentOutOfRangeException(nameof(weekendSurchargeRate), "Adicional de fim de semana nao pode ser negativo.");
        }

        LongStayThresholdDays = longStayThresholdDays;
        LongStayDiscountRate = longStayDiscountRate;
        ExtendedStayThresholdDays = extendedStayThresholdDays;
        ExtendedStayDiscountRate = extendedStayDiscountRate;
        WeekendSurchargeRate = weekendSurchargeRate;
    }

    public PricingBreakdown Calculate(Suite suite, StayPeriod period, int guestCount)
    {
        ArgumentNullException.ThrowIfNull(suite);

        if (period.Nights <= 0)
        {
            throw new ArgumentOutOfRangeException(nameof(period), "Periodo de hospedagem invalido.");
        }

        if (guestCount <= 0 || guestCount > suite.Capacity)
        {
            throw new SuiteCapacityExceededException(suite.Code, suite.Capacity, guestCount);
        }

        decimal grossTotal = 0.00m;
        for (int offset = 0; offset < period.Nights; offset++)
        {
            DateOnly night = period.CheckIn.AddDays(offset);
            bool isWeekend = night.DayOfWeek is DayOfWeek.Friday or DayOfWeek.Saturday;
            decimal nightlyRate = isWeekend && WeekendSurchargeRate > 0m
                ? suite.DailyRate * (1m + WeekendSurchargeRate)
                : suite.DailyRate;
            grossTotal += nightlyRate;
        }

        grossTotal = decimal.Round(grossTotal, 2, MidpointRounding.ToEven);

        decimal discountRate = period.Nights >= ExtendedStayThresholdDays
            ? ExtendedStayDiscountRate
            : period.Nights >= LongStayThresholdDays
                ? LongStayDiscountRate
                : 0.00m;

        decimal discountAmount = decimal.Round(grossTotal * discountRate, 2, MidpointRounding.ToEven);
        decimal netTotal = decimal.Round(grossTotal - discountAmount, 2, MidpointRounding.ToEven);

        return new PricingBreakdown(
            period.Nights,
            suite.DailyRate,
            grossTotal,
            discountRate,
            discountAmount,
            netTotal);
    }
}
