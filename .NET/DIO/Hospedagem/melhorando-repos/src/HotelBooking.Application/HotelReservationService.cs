using HotelBooking.Domain;

namespace HotelBooking.Application;

public sealed record HotelOccupancyReport(
    int TotalSuites,
    int OccupiedSuites,
    int AvailableSuites,
    decimal OccupancyPercentage,
    int ActiveReservations,
    int TotalCurrentGuests);

public sealed record HotelRevenueSummary(
    int TotalBookings,
    int CheckedOutBookings,
    int CancelledBookings,
    decimal ProjectedAndRealizedRevenue,
    decimal RealizedRevenue,
    decimal AverageReservationValue);

public sealed class HotelReservationService
{
    private readonly IStayPricingPolicy pricingPolicy;
    private readonly IHotelRepository repository;
    private readonly TimeProvider timeProvider;

    public HotelReservationService(
        IStayPricingPolicy pricingPolicy,
        IHotelRepository repository,
        TimeProvider? timeProvider = null)
    {
        this.pricingPolicy = pricingPolicy ?? throw new ArgumentNullException(nameof(pricingPolicy));
        this.repository = repository ?? throw new ArgumentNullException(nameof(repository));
        this.timeProvider = timeProvider ?? TimeProvider.System;
    }

    public Suite RegisterSuite(string code, SuiteCategory category, int capacity, decimal dailyRate)
    {
        var suite = new Suite(code, category, capacity, dailyRate);
        repository.AddSuite(suite);
        return suite;
    }

    public IReadOnlyCollection<Suite> ListSuites() =>
        repository.GetAllSuites();

    public IReadOnlyCollection<Suite> ListAvailableSuites(StayPeriod period, int guestCount)
    {
        if (guestCount <= 0)
        {
            throw new ArgumentOutOfRangeException(nameof(guestCount), "Quantidade de hospedes deve ser maior que zero.");
        }

        IReadOnlyCollection<Reservation> activeReservations = repository.GetAllReservations()
            .Where(r => r.Status is ReservationStatus.Confirmed or ReservationStatus.CheckedIn)
            .ToArray();

        return repository.GetAllSuites()
            .Where(suite =>
                suite.Capacity >= guestCount &&
                !activeReservations.Any(r =>
                    string.Equals(r.SuiteCode, suite.Code, StringComparison.OrdinalIgnoreCase) &&
                    r.Period.Overlaps(period)))
            .ToArray();
    }

    public Reservation CreateReservation(
        string suiteCode,
        IReadOnlyCollection<Guest> guests,
        StayPeriod period)
    {
        if (string.IsNullOrWhiteSpace(suiteCode))
        {
            throw new ArgumentException("Codigo da suite obrigatorio.", nameof(suiteCode));
        }

        ArgumentNullException.ThrowIfNull(guests);

        Guest[] guestArray = guests.ToArray();
        if (guestArray.Length == 0)
        {
            throw new ArgumentException("Informe ao menos um hospede para a reserva.", nameof(guests));
        }

        string normalizedCode = suiteCode.Trim().ToUpperInvariant();
        Suite suite = repository.FindSuiteByCode(normalizedCode)
            ?? throw new SuiteNotFoundException(normalizedCode);

        if (guestArray.Length > suite.Capacity)
        {
            throw new SuiteCapacityExceededException(suite.Code, suite.Capacity, guestArray.Length);
        }

        bool hasOverlap = repository.GetAllReservations()
            .Any(r =>
                string.Equals(r.SuiteCode, suite.Code, StringComparison.OrdinalIgnoreCase) &&
                r.Status is ReservationStatus.Confirmed or ReservationStatus.CheckedIn &&
                r.Period.Overlaps(period));

        if (hasOverlap)
        {
            throw new SuiteUnavailableException(suite.Code, period);
        }

        PricingBreakdown pricing = pricingPolicy.Calculate(suite, period, guestArray.Length);

        var reservation = new Reservation(
            Guid.NewGuid(),
            suite.Code,
            suite.Category,
            period,
            guestArray,
            pricing,
            ReservationStatus.Confirmed,
            timeProvider.GetUtcNow());

        repository.SaveReservation(reservation);
        return reservation;
    }

    public Reservation CreateReservationByDays(
        string suiteCode,
        IReadOnlyCollection<Guest> guests,
        int days)
    {
        DateOnly today = DateOnly.FromDateTime(timeProvider.GetUtcNow().UtcDateTime);
        StayPeriod period = StayPeriod.FromDays(today, days);
        return CreateReservation(suiteCode, guests, period);
    }

    public Reservation CheckIn(Guid reservationId)
    {
        Reservation existing = repository.FindReservationById(reservationId)
            ?? throw new ReservationNotFoundException(reservationId);

        if (existing.Status != ReservationStatus.Confirmed)
        {
            throw new InvalidReservationStateException(reservationId, existing.Status, "check-in");
        }

        Reservation updated = existing with
        {
            Status = ReservationStatus.CheckedIn,
            CheckedInAt = timeProvider.GetUtcNow()
        };

        repository.SaveReservation(updated);
        return updated;
    }

    public Reservation CheckOut(Guid reservationId)
    {
        Reservation existing = repository.FindReservationById(reservationId)
            ?? throw new ReservationNotFoundException(reservationId);

        if (existing.Status != ReservationStatus.CheckedIn)
        {
            throw new InvalidReservationStateException(reservationId, existing.Status, "check-out");
        }

        Reservation updated = existing with
        {
            Status = ReservationStatus.CheckedOut,
            CheckedOutAt = timeProvider.GetUtcNow()
        };

        repository.SaveReservation(updated);
        return updated;
    }

    public Reservation CancelReservation(Guid reservationId)
    {
        Reservation existing = repository.FindReservationById(reservationId)
            ?? throw new ReservationNotFoundException(reservationId);

        if (existing.Status != ReservationStatus.Confirmed)
        {
            throw new InvalidReservationStateException(reservationId, existing.Status, "cancelamento");
        }

        Reservation updated = existing with
        {
            Status = ReservationStatus.Cancelled,
            CancelledAt = timeProvider.GetUtcNow()
        };

        repository.SaveReservation(updated);
        return updated;
    }

    public IReadOnlyCollection<Reservation> ListReservations(ReservationStatus? status = null)
    {
        IReadOnlyCollection<Reservation> all = repository.GetAllReservations();
        return status.HasValue
            ? all.Where(r => r.Status == status.Value).ToArray()
            : all;
    }

    public HotelOccupancyReport GetOccupancyReport(DateOnly? referenceDate = null)
    {
        DateOnly targetDate = referenceDate ?? DateOnly.FromDateTime(timeProvider.GetUtcNow().UtcDateTime);
        IReadOnlyCollection<Suite> allSuites = repository.GetAllSuites();
        IReadOnlyCollection<Reservation> allReservations = repository.GetAllReservations();

        Reservation[] activeOnDate = allReservations
            .Where(r =>
                r.Status is ReservationStatus.Confirmed or ReservationStatus.CheckedIn &&
                r.Period.CheckIn <= targetDate &&
                targetDate < r.Period.CheckOut)
            .ToArray();

        int activeCount = allReservations.Count(r => r.Status is ReservationStatus.Confirmed or ReservationStatus.CheckedIn);
        int occupiedSuites = activeOnDate.Select(r => r.SuiteCode).Distinct(StringComparer.OrdinalIgnoreCase).Count();
        int availableSuites = Math.Max(0, allSuites.Count - occupiedSuites);
        decimal occupancyPct = allSuites.Count == 0
            ? 0.00m
            : decimal.Round((occupiedSuites * 100m) / allSuites.Count, 2, MidpointRounding.ToEven);
        int totalGuests = activeOnDate.Sum(r => r.GuestCount);

        return new HotelOccupancyReport(
            allSuites.Count,
            occupiedSuites,
            availableSuites,
            occupancyPct,
            activeCount,
            totalGuests);
    }

    public HotelRevenueSummary GetRevenueSummary()
    {
        IReadOnlyCollection<Reservation> all = repository.GetAllReservations();
        Reservation[] nonCancelled = all.Where(r => r.Status != ReservationStatus.Cancelled).ToArray();
        Reservation[] checkedOut = all.Where(r => r.Status == ReservationStatus.CheckedOut).ToArray();
        int cancelledCount = all.Count(r => r.Status == ReservationStatus.Cancelled);

        decimal realized = checkedOut.Sum(r => r.Pricing.NetTotal);
        decimal projectedAndRealized = nonCancelled.Sum(r => r.Pricing.NetTotal);
        decimal average = nonCancelled.Length == 0
            ? 0.00m
            : decimal.Round(projectedAndRealized / nonCancelled.Length, 2, MidpointRounding.ToEven);

        return new HotelRevenueSummary(
            all.Count,
            checkedOut.Length,
            cancelledCount,
            projectedAndRealized,
            realized,
            average);
    }
}
