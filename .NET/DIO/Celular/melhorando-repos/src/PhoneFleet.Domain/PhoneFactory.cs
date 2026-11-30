namespace PhoneFleet.Domain;

public delegate Smartphone PhoneBuilder(PhoneNumber number, string model, Imei imei, int storageGb, TimeProvider clock);

/// <summary>Registro de marcas: novas marcas entram via <see cref="Register"/>, sem alterar o codigo existente.</summary>
public sealed class PhoneFactory(TimeProvider clock)
{
    private readonly Dictionary<string, PhoneBuilder> builders = new(StringComparer.OrdinalIgnoreCase);

    public static PhoneFactory CreateDefault(TimeProvider clock)
    {
        var factory = new PhoneFactory(clock);
        factory.Register("Nokia", (n, m, i, g, c) => new Nokia(n, m, i, g, c));
        factory.Register("iPhone", (n, m, i, g, c) => new Iphone(n, m, i, g, c));
        factory.Register("Samsung", (n, m, i, g, c) => new Samsung(n, m, i, g, c));
        return factory;
    }

    public IReadOnlyCollection<string> Brands => builders.Keys.Order(StringComparer.OrdinalIgnoreCase).ToArray();

    public void Register(string brand, PhoneBuilder builder)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(brand);
        ArgumentNullException.ThrowIfNull(builder);
        builders[brand.Trim()] = builder;
    }

    public Smartphone Create(string brand, PhoneNumber number, string model, Imei imei, int storageGb) =>
        builders.TryGetValue(brand?.Trim() ?? string.Empty, out PhoneBuilder? builder)
            ? builder(number, model, imei, storageGb, clock)
            : throw new UnknownBrandException(brand ?? string.Empty);
}
