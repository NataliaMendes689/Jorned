using PhoneFleet.Domain;

namespace PhoneFleet.Application;

/// <summary>Casos de uso da frota: cadastra aparelhos e orquestra instalacao e chamadas, persistindo apos cada mudanca.</summary>
public sealed class PhoneFleetService(IPhoneRepository repository, PhoneFactory factory)
{
    public Smartphone Register(string brand, string number, string model, string imei, int storageGb)
    {
        Smartphone phone = factory.Create(brand, PhoneNumber.Parse(number), model, Imei.Parse(imei), storageGb);
        repository.Add(phone);
        return phone;
    }

    public IReadOnlyCollection<Smartphone> List() => repository.GetAll();

    public string InstallApp(Imei imei, AppPackage app) => Mutate(imei, phone => phone.InstallApp(app));

    public void UninstallApp(Imei imei, string appName) => Mutate(imei, phone => phone.UninstallApp(appName));

    public void Dial(Imei imei, PhoneNumber target) => Mutate(imei, phone => phone.Dial(target));

    public void ReceiveCall(Imei imei, PhoneNumber caller) => Mutate(imei, phone => phone.ReceiveCall(caller));

    public void Answer(Imei imei) => Mutate(imei, phone => phone.Answer());

    public CallRecord HangUp(Imei imei) => Mutate(imei, phone => phone.HangUp());

    private void Mutate(Imei imei, Action<Smartphone> action) =>
        Mutate(imei, phone =>
        {
            action(phone);
            return 0;
        });

    private T Mutate<T>(Imei imei, Func<Smartphone, T> action)
    {
        Smartphone phone = repository.Find(imei) ?? throw new PhoneNotFoundException(imei);
        T result = action(phone);
        repository.Save(phone);
        return result;
    }
}
