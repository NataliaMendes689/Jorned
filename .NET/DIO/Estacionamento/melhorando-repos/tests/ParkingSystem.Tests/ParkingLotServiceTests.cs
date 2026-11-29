using ParkingSystem.Application;
using ParkingSystem.Domain;
using Xunit;

namespace ParkingSystem.Tests;

public class ParkingLotServiceTests
{
    private sealed class FakeTimeProvider : TimeProvider
    {
        private DateTimeOffset now;

        public FakeTimeProvider(DateTimeOffset initialTime) => now = initialTime;

        public override DateTimeOffset GetUtcNow() => now;

        public void Advance(TimeSpan delta) => now = now.Add(delta);
    }

    [Fact]
    public void CheckInECheckOut_DevemControlarVagasCapacidadeDuplicidadeERelatorios()
    {
        var clock = new FakeTimeProvider(new DateTimeOffset(2026, 11, 29, 12, 0, 0, TimeSpan.Zero));
        var policy = new StandardParkingPricingStrategy(5.00m, 3.00m, gracePeriodMinutes: 15);
        var repo = new InMemoryParkingRepository();
        var service = new ParkingLotService(capacity: 2, policy, repo, clock);

        LicensePlate placa1 = LicensePlate.Parse("ABC1D23");
        LicensePlate placa2 = LicensePlate.Parse("XYZ-9876");
        LicensePlate placa3 = LicensePlate.Parse("DEF2E45");

        ParkingTicket t1 = service.CheckIn(placa1, VehicleType.Car);
        Assert.Equal(1, t1.SpotNumber);

        Assert.Throws<VehicleAlreadyParkedException>(() => service.CheckIn(placa1, VehicleType.Car));

        ParkingTicket t2 = service.CheckIn(placa2, VehicleType.Motorcycle);
        Assert.Equal(2, t2.SpotNumber);
        Assert.Throws<ParkingFullException>(() => service.CheckIn(placa3, VehicleType.Car));

        // Avanca 2h -> valor carro = 5 + 3 * 2 = 11.00
        clock.Advance(TimeSpan.FromHours(2));
        ParkingReceipt r1 = service.CheckOut(placa1);
        Assert.Equal(11.00m, r1.TotalCharged);
        Assert.Equal(1, r1.SpotNumber);

        // Nova entrada deve reutilizar vaga #1 recem-liberada
        ParkingTicket t3 = service.CheckIn(placa3, VehicleType.Truck);
        Assert.Equal(1, t3.SpotNumber);

        OccupancyReport occupancy = service.GetOccupancyReport();
        Assert.Equal(2, occupancy.Capacity);
        Assert.Equal(2, occupancy.OccupiedSpots);
        Assert.Equal(0, occupancy.AvailableSpots);
        Assert.Equal(100.00m, occupancy.OccupancyPercentage);

        RevenueSummary revenue = service.GetRevenueSummary();
        Assert.Equal(1, revenue.CompletedSessions);
        Assert.Equal(11.00m, revenue.TotalRevenue);
        Assert.Equal(11.00m, revenue.AverageTicket);
    }

    [Fact]
    public void JsonParkingRepository_DevePersistirERecarregarEstadoNoDisco()
    {
        string tempFile = Path.Combine(Path.GetTempPath(), $"parking-test-{Guid.NewGuid():N}.json");
        try
        {
            var clock = new FakeTimeProvider(new DateTimeOffset(2026, 11, 29, 14, 0, 0, TimeSpan.Zero));
            var policy = new StandardParkingPricingStrategy(5.00m, 4.00m, gracePeriodMinutes: 15);
            var repo1 = new JsonParkingRepository(tempFile);
            var service1 = new ParkingLotService(capacity: 5, policy, repo1, clock);

            LicensePlate plate = LicensePlate.Parse("BRA2E19");
            service1.CheckIn(plate, VehicleType.Car);
            service1.CheckOutWithExplicitHours(plate, hours: 3);

            LicensePlate parked = LicensePlate.Parse("AAA-1111");
            service1.CheckIn(parked, VehicleType.Motorcycle);

            // Reabre em nova instancia apontando para o mesmo JSON
            var repo2 = new JsonParkingRepository(tempFile);
            var service2 = new ParkingLotService(capacity: 5, policy, repo2, clock);

            Assert.Single(service2.ListActiveTickets());
            Assert.NotNull(service2.FindActiveTicket(parked));
            Assert.Equal(17.00m, service2.GetRevenueSummary().TotalRevenue);
        }
        finally
        {
            if (File.Exists(tempFile))
            {
                File.Delete(tempFile);
            }
        }
    }
}
