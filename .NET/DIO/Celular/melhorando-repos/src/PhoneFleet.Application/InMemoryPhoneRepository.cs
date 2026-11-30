using PhoneFleet.Domain;

namespace PhoneFleet.Application;

public class InMemoryPhoneRepository : IPhoneRepository
{
    private readonly Dictionary<Imei, Smartphone> phones = [];

    public virtual void Add(Smartphone phone)
    {
        ArgumentNullException.ThrowIfNull(phone);
        if (!phones.TryAdd(phone.Imei, phone))
        {
            throw new DuplicatePhoneException(phone.Imei);
        }
    }

    public Smartphone? Find(Imei imei) => phones.GetValueOrDefault(imei);

    public IReadOnlyCollection<Smartphone> GetAll() =>
        phones.Values.OrderBy(p => p.Imei.Value, StringComparer.Ordinal).ToArray();

    public virtual void Save(Smartphone phone)
    {
        ArgumentNullException.ThrowIfNull(phone);
        phones[phone.Imei] = phone;
    }
}
