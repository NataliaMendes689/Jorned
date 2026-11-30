namespace PhoneFleet.Domain;

public sealed class Nokia(PhoneNumber number, string model, Imei imei, int storageGb, TimeProvider clock)
    : Smartphone(number, model, imei, storageGb, clock)
{
    private static readonly GooglePlayStore PlayStore = new();

    public override string Brand => "Nokia";

    public override IAppStore Store => PlayStore;

    protected override int SystemReservedMb => 4096;
}

public sealed class Iphone(PhoneNumber number, string model, Imei imei, int storageGb, TimeProvider clock)
    : Smartphone(number, model, imei, storageGb, clock)
{
    private static readonly AppleAppStore AppStore = new();

    public override string Brand => "iPhone";

    public override IAppStore Store => AppStore;

    protected override int SystemReservedMb => 6144;
}

/// <summary>Terceira marca adicionada sem alterar <see cref="Smartphone"/> nem as demais (aberto/fechado).</summary>
public sealed class Samsung(PhoneNumber number, string model, Imei imei, int storageGb, TimeProvider clock)
    : Smartphone(number, model, imei, storageGb, clock)
{
    private static readonly GalaxyStore Galaxy = new();

    public override string Brand => "Samsung";

    public override IAppStore Store => Galaxy;

    protected override int SystemReservedMb => 8192;
}
