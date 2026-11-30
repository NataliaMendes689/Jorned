using System.Text.Json;
using PhoneFleet.Domain;

namespace PhoneFleet.Application;

/// <summary>
/// Repositorio em memoria com espelho em arquivo JSON. Persiste identidade e aplicativos;
/// o estado de chamada e o historico sao transitorios e reiniciam em Idle.
/// </summary>
public sealed class JsonPhoneRepository : InMemoryPhoneRepository
{
    private sealed record PersistedApp(string Name, int SizeMb, AppPlatform Platform);

    private sealed record PersistedPhone(
        string Brand,
        string Number,
        string Model,
        string Imei,
        int StorageGb,
        List<PersistedApp> Apps);

    private static readonly JsonSerializerOptions JsonOptions = new() { WriteIndented = true };

    private readonly string filePath;

    public JsonPhoneRepository(string filePath, PhoneFactory factory)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(filePath);
        ArgumentNullException.ThrowIfNull(factory);
        this.filePath = filePath;
        Load(factory);
    }

    public override void Add(Smartphone phone)
    {
        base.Add(phone);
        Persist();
    }

    public override void Save(Smartphone phone)
    {
        base.Save(phone);
        Persist();
    }

    private void Load(PhoneFactory factory)
    {
        if (!File.Exists(filePath))
        {
            return;
        }

        string content = File.ReadAllText(filePath);
        if (string.IsNullOrWhiteSpace(content))
        {
            return;
        }

        List<PersistedPhone> items = JsonSerializer.Deserialize<List<PersistedPhone>>(content, JsonOptions) ?? [];
        foreach (PersistedPhone item in items)
        {
            Smartphone phone = factory.Create(
                item.Brand,
                PhoneNumber.Parse(item.Number),
                item.Model,
                Imei.Parse(item.Imei),
                item.StorageGb);

            foreach (PersistedApp app in item.Apps)
            {
                phone.InstallApp(new AppPackage(app.Name, app.SizeMb, app.Platform));
            }

            base.Add(phone);
        }
    }

    private void Persist()
    {
        string? directory = Path.GetDirectoryName(filePath);
        if (!string.IsNullOrWhiteSpace(directory))
        {
            Directory.CreateDirectory(directory);
        }

        List<PersistedPhone> items = GetAll()
            .Select(p => new PersistedPhone(
                p.Brand,
                p.Number.Value,
                p.Model,
                p.Imei.Value,
                p.StorageGb,
                p.InstalledApps.Select(a => new PersistedApp(a.Name, a.SizeMb, a.Platform)).ToList()))
            .ToList();

        File.WriteAllText(filePath, JsonSerializer.Serialize(items, JsonOptions));
    }
}
