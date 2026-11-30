using HotelBooking.Domain;
using Xunit;

namespace HotelBooking.Tests;

public class StayPricingPolicyTests
{
    [Theory]
    [InlineData(1, 100.00, 0.00, 0.00, 100.00)]
    [InlineData(5, 30.00, 0.00, 0.00, 150.00)]
    [InlineData(9, 100.00, 0.00, 0.00, 900.00)]
    [InlineData(10, 30.00, 0.10, 30.00, 270.00)]
    [InlineData(15, 200.00, 0.10, 300.00, 2700.00)]
    [InlineData(20, 100.00, 0.15, 300.00, 1700.00)]
    public void Calculate_DeveAplicarRegrasDeDescontoPorLongaEstadia(
        int nights,
        decimal dailyRate,
        decimal expectedDiscountRate,
        decimal expectedDiscountAmount,
        decimal expectedNetTotal)
    {
        var suite = new Suite("P301", SuiteCategory.Premium, capacity: 2, dailyRate: dailyRate);
        var period = StayPeriod.FromDays(new DateOnly(2026, 11, 2), nights);
        var policy = new StandardHotelPricingPolicy();

        PricingBreakdown breakdown = policy.Calculate(suite, period, guestCount: 2);

        Assert.Equal(nights, breakdown.Nights);
        Assert.Equal(expectedDiscountRate, breakdown.DiscountRate);
        Assert.Equal(expectedDiscountAmount, breakdown.DiscountAmount);
        Assert.Equal(expectedNetTotal, breakdown.NetTotal);
    }

    [Fact]
    public void Calculate_DeveAplicarAdicionalDeFimDeSemanaEmSextaESabado()
    {
        // 2026-11-27 is Friday, 2026-11-28 is Saturday, 2026-11-29 is Sunday -> 2 weekend nights + 1 weekday night
        var suite = new Suite("E201", SuiteCategory.Executive, capacity: 2, dailyRate: 100.00m);
        var period = new StayPeriod(new DateOnly(2026, 11, 27), new DateOnly(2026, 11, 30));
        var policy = new StandardHotelPricingPolicy(weekendSurchargeRate: 0.20m);

        PricingBreakdown breakdown = policy.Calculate(suite, period, guestCount: 1);

        // 120 + 120 + 100 = 340.00
        Assert.Equal(3, breakdown.Nights);
        Assert.Equal(340.00m, breakdown.GrossTotal);
        Assert.Equal(340.00m, breakdown.NetTotal);
    }

    [Fact]
    public void StayPeriod_DeveRejeitarCheckOutAnteriorOuIgualAoCheckIn()
    {
        var day = new DateOnly(2026, 11, 10);

        Assert.Throws<ArgumentException>(() => new StayPeriod(day, day));
        Assert.Throws<ArgumentException>(() => new StayPeriod(day, day.AddDays(-1)));
        Assert.Throws<ArgumentOutOfRangeException>(() => StayPeriod.FromDays(day, 0));
    }
}
