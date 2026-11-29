namespace ParkingSystem.Domain;

public interface IPricingStrategy
{
    decimal CalculateTotal(TimeSpan duration, VehicleType vehicleType);
}

public sealed class StandardParkingPricingStrategy : IPricingStrategy
{
    public decimal InitialFee { get; }
    public decimal HourlyRate { get; }
    public int GracePeriodMinutes { get; }
    public decimal? DailyCap { get; }

    public StandardParkingPricingStrategy(
        decimal initialFee,
        decimal hourlyRate,
        int gracePeriodMinutes = 15,
        decimal? dailyCap = null)
    {
        if (initialFee < 0)
        {
            throw new ArgumentOutOfRangeException(nameof(initialFee), "Preco inicial nao pode ser negativo.");
        }
        if (hourlyRate < 0)
        {
            throw new ArgumentOutOfRangeException(nameof(hourlyRate), "Preco por hora nao pode ser negativo.");
        }
        if (gracePeriodMinutes < 0)
        {
            throw new ArgumentOutOfRangeException(nameof(gracePeriodMinutes), "Tolerancia nao pode ser negativa.");
        }
        if (dailyCap is < 0)
        {
            throw new ArgumentOutOfRangeException(nameof(dailyCap), "Teto diario nao pode ser negativo.");
        }

        InitialFee = initialFee;
        HourlyRate = hourlyRate;
        GracePeriodMinutes = gracePeriodMinutes;
        DailyCap = dailyCap;
    }

    public decimal CalculateTotal(TimeSpan duration, VehicleType vehicleType)
    {
        if (duration < TimeSpan.Zero)
        {
            throw new ArgumentOutOfRangeException(nameof(duration), "Duracao nao pode ser negativa.");
        }

        if (duration.TotalMinutes <= GracePeriodMinutes)
        {
            return 0.00m;
        }

        int billableHours = (int)Math.Ceiling(duration.TotalHours);
        decimal multiplier = vehicleType switch
        {
            VehicleType.Motorcycle => 0.7m,
            VehicleType.Car => 1.0m,
            VehicleType.Truck => 1.5m,
            _ => throw new ArgumentOutOfRangeException(nameof(vehicleType))
        };

        decimal rawTotal = (InitialFee + HourlyRate * billableHours) * multiplier;
        decimal rounded = decimal.Round(rawTotal, 2, MidpointRounding.ToEven);

        if (DailyCap.HasValue)
        {
            decimal capped = decimal.Round(DailyCap.Value * multiplier, 2, MidpointRounding.ToEven);
            return Math.Min(rounded, capped);
        }

        return rounded;
    }
}
