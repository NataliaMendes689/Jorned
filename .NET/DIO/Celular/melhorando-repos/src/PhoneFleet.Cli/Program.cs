using System.Text;
using PhoneFleet.Application;
using PhoneFleet.Domain;

Console.OutputEncoding = Encoding.UTF8;

var clock = TimeProvider.System;
PhoneFactory factory = PhoneFactory.CreateDefault(clock);
IPhoneRepository repository = args.Length > 0
    ? new JsonPhoneRepository(args[0], factory)
    : new InMemoryPhoneRepository();
var service = new PhoneFleetService(repository, factory);

Console.WriteLine("=== PhoneFleet: demonstracao ===");

if (service.List().Count == 0)
{
    service.Register("Nokia", "11999990001", "G42", "356938035643809", 128);
    service.Register("iPhone", "11999990002", "15 Pro", "490154203237518", 256);
    service.Register("Samsung", "11999990003", "Galaxy S24", "353329076543210", 256);
}

foreach (Smartphone phone in service.List())
{
    Console.WriteLine($"{phone.Brand} {phone.Model} | {phone.Number} | IMEI {phone.Imei} | {phone.StorageGb} GB");

    AppPlatform platform = phone.Store.Platform;
    TryRun(() => Console.WriteLine("  " + service.InstallApp(phone.Imei, new AppPackage("WhatsApp", 250, platform))));
    TryRun(() => Console.WriteLine("  " + service.InstallApp(phone.Imei, new AppPackage("WhatsApp", 250, platform))));
    TryRun(() => Console.WriteLine("  " + service.InstallApp(phone.Imei, new AppPackage("Jogo Pesado", 900000, platform))));

    PhoneNumber peer = PhoneNumber.Parse("21988880000");
    TryRun(() =>
    {
        service.ReceiveCall(phone.Imei, peer);
        service.Answer(phone.Imei);
        CallRecord record = service.HangUp(phone.Imei);
        Console.WriteLine($"  Chamada {record.Direction} com {record.Peer}: {record.Outcome}");
        service.HangUp(phone.Imei);
    });

    Console.WriteLine($"  Livre: {phone.FreeStorageMb} MB | Apps: {phone.InstalledApps.Count}");
    Console.WriteLine();
}

static void TryRun(Action action)
{
    try
    {
        action();
    }
    catch (PhoneDomainException ex)
    {
        Console.WriteLine($"  [regra violada] {ex.Message}");
    }
}
