namespace HotelBooking.Domain;

public interface IHotelRepository
{
    void AddSuite(Suite suite);
    Suite? FindSuiteByCode(string suiteCode);
    IReadOnlyCollection<Suite> GetAllSuites();

    void SaveReservation(Reservation reservation);
    Reservation? FindReservationById(Guid reservationId);
    IReadOnlyCollection<Reservation> GetAllReservations();
}
