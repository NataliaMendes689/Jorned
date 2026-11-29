using ParkingSystem.Domain;
using Xunit;

namespace ParkingSystem.Tests;

public class PricingStrategyTests
{
    [Fact]
    public void CalculateTotal_DeveIsentarDentroDoPeriodoDeTolerancia()
    {
        var policy = new StandardParkingPricingStrategy(initialFee: 5.00m, hourlyRate: 4.00m, gracePeriodMinutes: 15);

        Assert.Equal(0.00m, policy.CalculateTotal(TimeSpan.FromMinutes(15), VehicleType.Car));
        Assert.Equal(0.00m, policy.CalculateTotal(TimeSpan.FromMinutes(10), VehicleType.Truck));
    }

    [Theory]
    [InlineData(61, VehicleType.Car, 13.00)]          // ceil(61min) = 2h -> (5 + 4*2)*1.0 = 13.00
    [InlineData(61, VehicleType.Motorcycle, 9.10)]    // 13.00 * 0.7 = 9.10
    [InlineData(61, VehicleType.Truck, 19.50)]        // 13.00 * 1.5 = 19.50
    public void CalculateTotal_DeveArredondarHorasParaCimaEAplicarMultiplicador(
        int minutes,
        VehicleType vehicleType,
        decimal expected)
    {
        var policy = new StandardParkingPricingStrategy(initialFee: 5.00m, hourlyRate: 4.00m, gracePeriodMinutes: 15);

        decimal actual = policy.CalculateTotal(TimeSpan.FromMinutes(minutes), vehicleType);

        Assert.Equal(expected, actual);
    }

    [Fact]
    public void CalculateTotal_DeveRespeitarTetoDiarioPorCategoria()
    {
        var policy = new StandardParkingPricingStrategy(
            initialFee: 5.00m,
            hourlyRate: 10.00m,
            gracePeriodMinutes: 15,
            dailyCap: 40.00m);

        Assert.Equal(40.00m, policy.CalculateTotal(TimeSpan.FromHours(12), VehicleType.Car));
        Assert.Equal(28.00m, policy.CalculateTotal(TimeSpan.FromHours(12), VehicleType.Motorcycle));
        Assert.Equal(60.00m, policy.CalculateTotal(TimeSpan.FromHours(12), VehicleType.Truck));
    }
}
