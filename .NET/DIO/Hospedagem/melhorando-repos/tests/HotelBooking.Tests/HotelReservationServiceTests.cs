using HotelBooking.Application;
using HotelBooking.Domain;
using Xunit;

namespace HotelBooking.Tests;

public class HotelReservationServiceTests
{
    private sealed class FakeTimeProvider : TimeProvider
    {
        private DateTimeOffset now;

        public FakeTimeProvider(DateTimeOffset initialTime) => now = initialTime;

        public override DateTimeOffset GetUtcNow() => now;

        public void Advance(TimeSpan delta) => now = now.Add(delta);
    }

    private static Guest BuildGuest(string firstName, string lastName, string rawDoc) =>
        new(firstName, lastName, GuestDocument.Parse(rawDoc));

    [Fact]
    public void CreateReservation_DeveValidarCapacidadeEConflitoDeDatas()
    {
        var clock = new FakeTimeProvider(new DateTimeOffset(2026, 11, 10, 14, 0, 0, TimeSpan.Zero));
        var service = new HotelReservationService(new StandardHotelPricingPolicy(), new InMemoryHotelRepository(), clock);

        service.RegisterSuite("P301", SuiteCategory.Premium, capacity: 2, dailyRate: 300.00m);

        Guest g1 = BuildGuest("Ana", "Silva", "52998224725");
        Guest g2 = BuildGuest("Bruno", "Lima", "12345678909");
        Guest g3 = BuildGuest("Carla", "Souza", "98765432100");

        var period = new StayPeriod(new DateOnly(2026, 11, 15), new DateOnly(2026, 11, 20));

        // 3 hospedes em suite para 2 -> SuiteCapacityExceededException
        Assert.Throws<SuiteCapacityExceededException>(() =>
            service.CreateReservation("P301", [g1, g2, g3], period));

        // Reserva valida para 2 hospedes
        Reservation confirmed = service.CreateReservation("P301", [g1, g2], period);
        Assert.Equal(ReservationStatus.Confirmed, confirmed.Status);
        Assert.Equal(2, confirmed.GuestCount);
        Assert.Equal(1500.00m, confirmed.Pricing.NetTotal);

        // Periodo sobreposto na mesma suite -> SuiteUnavailableException
        var overlapping = new StayPeriod(new DateOnly(2026, 11, 18), new DateOnly(2026, 11, 22));
        Assert.Throws<SuiteUnavailableException>(() =>
            service.CreateReservation("P301", [g1], overlapping));

        // Periodo adjacente (check-out 20 -> check-in 20) deve ser aceito
        var adjacent = new StayPeriod(new DateOnly(2026, 11, 20), new DateOnly(2026, 11, 22));
        Reservation second = service.CreateReservation("P301", [g3], adjacent);
        Assert.Equal(ReservationStatus.Confirmed, second.Status);
    }

    [Fact]
    public void CicloDeVidaECancelamento_DevemAtualizarDisponibilidadeERelatorios()
    {
        var clock = new FakeTimeProvider(new DateTimeOffset(2026, 11, 10, 12, 0, 0, TimeSpan.Zero));
        var service = new HotelReservationService(new StandardHotelPricingPolicy(), new InMemoryHotelRepository(), clock);

        service.RegisterSuite("S101", SuiteCategory.Standard, capacity: 2, dailyRate: 200.00m);
        service.RegisterSuite("E201", SuiteCategory.Executive, capacity: 4, dailyRate: 350.00m);

        Guest g1 = BuildGuest("Lucas", "Mendes", "52998224725");
        Guest g2 = BuildGuest("Marina", "Costa", "AB123456");

        // Reserva de 10 dias -> 10% de desconto: 10 * 200 * 0.9 = 1800.00
        Reservation res1 = service.CreateReservationByDays("S101", [g1, g2], days: 10);
        Assert.Equal(1800.00m, res1.Pricing.NetTotal);
        Assert.Equal(0.10m, res1.Pricing.DiscountRate);

        // Nao permite check-out antes de check-in
        Assert.Throws<InvalidReservationStateException>(() => service.CheckOut(res1.ReservationId));

        // Check-in e relatorio de ocupacao
        Reservation checkedIn = service.CheckIn(res1.ReservationId);
        Assert.Equal(ReservationStatus.CheckedIn, checkedIn.Status);

        // Nao permite cancelar apos check-in
        Assert.Throws<InvalidReservationStateException>(() => service.CancelReservation(res1.ReservationId));

        HotelOccupancyReport occupancy = service.GetOccupancyReport(new DateOnly(2026, 11, 12));
        Assert.Equal(2, occupancy.TotalSuites);
        Assert.Equal(1, occupancy.OccupiedSuites);
        Assert.Equal(1, occupancy.AvailableSuites);
        Assert.Equal(50.00m, occupancy.OccupancyPercentage);
        Assert.Equal(2, occupancy.TotalCurrentGuests);

        // Suites disponiveis para 3 hospedes no mesmo periodo -> apenas E201
        IReadOnlyCollection<Suite> available = service.ListAvailableSuites(res1.Period, guestCount: 3);
        Suite availableSuite = Assert.Single(available);
        Assert.Equal("E201", availableSuite.Code);

        // Reserva na E201 seguida de cancelamento libera o periodo
        Reservation res2 = service.CreateReservation("E201", [g1], res1.Period);
        Reservation cancelled = service.CancelReservation(res2.ReservationId);
        Assert.Equal(ReservationStatus.Cancelled, cancelled.Status);

        Assert.Single(service.ListAvailableSuites(res1.Period, guestCount: 3));

        // Check-out finaliza e contabiliza receita realizada
        clock.Advance(TimeSpan.FromDays(10));
        Reservation checkedOut = service.CheckOut(res1.ReservationId);
        Assert.Equal(ReservationStatus.CheckedOut, checkedOut.Status);

        HotelRevenueSummary revenue = service.GetRevenueSummary();
        Assert.Equal(2, revenue.TotalBookings);
        Assert.Equal(1, revenue.CheckedOutBookings);
        Assert.Equal(1, revenue.CancelledBookings);
        Assert.Equal(1800.00m, revenue.RealizedRevenue);
        Assert.Equal(1800.00m, revenue.ProjectedAndRealizedRevenue);
    }

    [Fact]
    public void JsonHotelRepository_DevePersistirERecarregarSuitesEReservas()
    {
        string tempFile = Path.Combine(Path.GetTempPath(), $"hotel-test-{Guid.NewGuid():N}.json");
        try
        {
            var clock = new FakeTimeProvider(new DateTimeOffset(2026, 11, 10, 15, 0, 0, TimeSpan.Zero));
            var repo1 = new JsonHotelRepository(tempFile);
            var service1 = new HotelReservationService(new StandardHotelPricingPolicy(), repo1, clock);

            service1.RegisterSuite("P301", SuiteCategory.Premium, capacity: 3, dailyRate: 400.00m);
            Guest guest = BuildGuest("Clara", "Rocha", "52998224725");
            Reservation created = service1.CreateReservationByDays("P301", [guest], days: 10);
            service1.CheckIn(created.ReservationId);

            // Recarrega em nova instancia apontando para o mesmo arquivo JSON
            var repo2 = new JsonHotelRepository(tempFile);
            var service2 = new HotelReservationService(new StandardHotelPricingPolicy(), repo2, clock);

            Suite reloadedSuite = Assert.Single(service2.ListSuites());
            Assert.Equal("P301", reloadedSuite.Code);

            Reservation reloadedReservation = Assert.Single(service2.ListReservations());
            Assert.Equal(ReservationStatus.CheckedIn, reloadedReservation.Status);
            Assert.Equal(3600.00m, reloadedReservation.Pricing.NetTotal);
            Assert.Equal("529.982.247-25", reloadedReservation.Guests[0].Document.ToFormattedString());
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
