namespace PhoneFleet.Domain;

public enum AppPlatform
{
    Android,
    Ios
}

/// <summary>Aplicativo publicavel em uma loja. Invariantes: nome nao vazio e tamanho positivo.</summary>
public sealed record AppPackage
{
    public AppPackage(string name, int sizeMb, AppPlatform platform)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(name);
        ArgumentOutOfRangeException.ThrowIfNegativeOrZero(sizeMb);

        Name = name.Trim();
        SizeMb = sizeMb;
        Platform = platform;
    }

    public string Name { get; }

    public int SizeMb { get; }

    public AppPlatform Platform { get; }
}
