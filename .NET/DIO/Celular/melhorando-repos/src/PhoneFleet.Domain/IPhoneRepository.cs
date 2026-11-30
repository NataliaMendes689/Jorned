namespace PhoneFleet.Domain;

public interface IPhoneRepository
{
    void Add(Smartphone phone);

    Smartphone? Find(Imei imei);

    IReadOnlyCollection<Smartphone> GetAll();

    void Save(Smartphone phone);
}
