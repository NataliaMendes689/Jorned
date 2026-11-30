namespace PhoneFleet.Domain;

/// <summary>
/// Regras de loja por plataforma. Cada loja valida o pacote e descreve a instalacao;
/// o aparelho cuida de duplicidade e armazenamento (template method em <see cref="Smartphone"/>).
/// </summary>
public interface IAppStore
{
    string Name { get; }

    AppPlatform Platform { get; }

    void EnsureAllowed(AppPackage app);

    string DescribeInstallation(AppPackage app, Smartphone phone);
}

public abstract class AppStoreBase(string name, AppPlatform platform, int maxPackageMb) : IAppStore
{
    public string Name { get; } = name;

    public AppPlatform Platform { get; } = platform;

    public int MaxPackageMb { get; } = maxPackageMb;

    public void EnsureAllowed(AppPackage app)
    {
        if (app.Platform != Platform)
        {
            throw new UnsupportedPlatformException(app.Name, app.Platform, Name);
        }

        if (app.SizeMb > MaxPackageMb)
        {
            throw new AppRejectedByStoreException(app.Name, $"pacote acima de {MaxPackageMb} MB.");
        }
    }

    public string DescribeInstallation(AppPackage app, Smartphone phone) =>
        $"Instalando o aplicativo {app.Name} pela {Name} ({phone.Brand} {phone.Model})...";
}

public sealed class GooglePlayStore() : AppStoreBase("Google Play Store", AppPlatform.Android, 2048);

public sealed class GalaxyStore() : AppStoreBase("Galaxy Store", AppPlatform.Android, 8192);

public sealed class AppleAppStore() : AppStoreBase("App Store", AppPlatform.Ios, 4096);
