using Xunit;
using PhoneFleet.Application;
using PhoneFleet.Domain;

namespace PhoneFleet.Tests;

public class FactoryTests
{
    [Fact]
    public void Create_UnknownBrand_Throws()
    {
        PhoneFactory factory = PhoneFactory.CreateDefault(TimeProvider.System);

        Assert.Throws<UnknownBrandException>(() =>
            factory.Create("Marca X", PhoneNumber.Parse("11999990001"), "M", Imei.Parse("356938035643809"), 64));
    }

    [Fact]
    public void Register_NewBrand_WorksWithoutChangingExistingCode()
    {
        PhoneFactory factory = PhoneFactory.CreateDefault(TimeProvider.System);
        factory.Register("Motorola", (n, m, i, g, c) => new Nokia(n, m, i, g, c));

        Smartphone phone = factory.Create("motorola", PhoneNumber.Parse("11999990001"), "E", Imei.Parse("356938035643809"), 64);

        Assert.NotNull(phone);
        Assert.Contains("Motorola", factory.Brands);
    }
}

public class FleetServiceTests
{
    private static PhoneFleetService Build() =>
        new(new InMemoryPhoneRepository(), PhoneFactory.CreateDefault(TimeProvider.System));

    [Fact]
    public void Register_DuplicateImei_Throws()
    {
        PhoneFleetService service = Build();
        service.Register("Nokia", "11999990001", "G42", "356938035643809", 128);

        Assert.Throws<DuplicatePhoneException>(() =>
            service.Register("iPhone", "11999990002", "15", "35-693803-564380-9", 128));
    }

    [Fact]
    public void Install_UnknownPhone_Throws() =>
        Assert.Throws<PhoneNotFoundException>(() =>
            Build().InstallApp(Imei.Parse("356938035643809"), new AppPackage("X", 1, AppPlatform.Android)));

    [Fact]
    public void CallFlow_ThroughService()
    {
        PhoneFleetService service = Build();
        Smartphone phone = service.Register("Samsung", "11999990003", "S24", "353329076543210", 256);

        service.Dial(phone.Imei, PhoneNumber.Parse("21988880000"));
        service.Answer(phone.Imei);
        CallRecord record = service.HangUp(phone.Imei);

        Assert.Equal(CallOutcome.Completed, record.Outcome);
    }
}

public sealed class JsonRepositoryTests : IDisposable
{
    private readonly string path = Path.Combine(Path.GetTempPath(), $"phonefleet-{Guid.NewGuid():N}.json");

    public void Dispose()
    {
        if (File.Exists(path))
        {
            File.Delete(path);
        }
    }

    [Fact]
    public void RoundTrip_PreservesPhonesAndApps()
    {
        PhoneFactory factory = PhoneFactory.CreateDefault(TimeProvider.System);
        var first = new PhoneFleetService(new JsonPhoneRepository(path, factory), factory);
        Smartphone phone = first.Register("iPhone", "11999990002", "15 Pro", "490154203237518", 256);
        first.InstallApp(phone.Imei, new AppPackage("Fotos", 300, AppPlatform.Ios));

        var second = new JsonPhoneRepository(path, factory);
        Smartphone loaded = Assert.Single(second.GetAll());

        Assert.Equal("iPhone", loaded.Brand);
        Assert.Equal(phone.Imei, loaded.Imei);
        Assert.Equal("Fotos", Assert.Single(loaded.InstalledApps).Name);
        Assert.Equal(CallState.Idle, loaded.CallState);
    }

    [Fact]
    public void MissingFile_StartsEmpty() =>
        Assert.Empty(new JsonPhoneRepository(path, PhoneFactory.CreateDefault(TimeProvider.System)).GetAll());
}
