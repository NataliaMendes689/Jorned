namespace HotelBooking.Domain;

public sealed class DuplicateSuiteCodeException : InvalidOperationException
{
    public DuplicateSuiteCodeException(string suiteCode)
        : base($"A suite '{suiteCode}' ja esta cadastrada.") { }
}

public sealed class SuiteNotFoundException : KeyNotFoundException
{
    public SuiteNotFoundException(string suiteCode)
        : base($"Suite '{suiteCode}' nao encontrada.") { }
}

public sealed class SuiteCapacityExceededException : InvalidOperationException
{
    public SuiteCapacityExceededException(string suiteCode, int capacity, int requestedGuests)
        : base($"A suite '{suiteCode}' comporta no maximo {capacity} hospede(s), mas foram informados {requestedGuests}.") { }
}

public sealed class SuiteUnavailableException : InvalidOperationException
{
    public SuiteUnavailableException(string suiteCode, StayPeriod period)
        : base($"A suite '{suiteCode}' ja possui reserva ativa entre {period.CheckIn:yyyy-MM-dd} e {period.CheckOut:yyyy-MM-dd}.") { }
}

public sealed class ReservationNotFoundException : KeyNotFoundException
{
    public ReservationNotFoundException(Guid reservationId)
        : base($"Reserva '{reservationId}' nao encontrada.") { }
}

public sealed class InvalidReservationStateException : InvalidOperationException
{
    public InvalidReservationStateException(Guid reservationId, ReservationStatus currentStatus, string action)
        : base($"Nao e possivel realizar '{action}' na reserva '{reservationId}' com status '{currentStatus}'.") { }
}
