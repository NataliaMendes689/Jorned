namespace ParkingSystem.Domain;

public interface IParkingRepository
{
    ParkingTicket? FindActiveByPlate(LicensePlate plate);
    IReadOnlyCollection<ParkingTicket> GetAllActive();
    void SaveActive(ParkingTicket ticket);
    bool RemoveActive(LicensePlate plate);
    void AddReceipt(ParkingReceipt receipt);
    IReadOnlyCollection<ParkingReceipt> GetAllReceipts();
}
