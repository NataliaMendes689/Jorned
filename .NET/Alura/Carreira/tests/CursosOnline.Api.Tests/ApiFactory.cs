using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.Extensions.Configuration;

namespace CursosOnline.Api.Tests;

public class ApiFactory : WebApplicationFactory<Program>
{
    public const string AdminEmail = "admin@teste.local";
    public const string AdminPassword = "Admin@123456";

    private readonly string _databasePath = Path.Combine(Path.GetTempPath(), $"cursosonline-testes-{Guid.NewGuid():N}.db");

    protected override void ConfigureWebHost(IWebHostBuilder builder)
    {
        builder.UseEnvironment("Development");

        builder.ConfigureAppConfiguration((_, configuration) =>
        {
            configuration.AddInMemoryCollection(new Dictionary<string, string?>
            {
                ["ConnectionStrings:Default"] = $"Data Source={_databasePath}",
                ["Jwt:Key"] = "chave-de-teste-com-mais-de-trinta-e-dois-bytes",
                ["Jwt:Issuer"] = "CursosOnline.Api",
                ["Jwt:Audience"] = "CursosOnline.Client",
                ["Jwt:ExpiresMinutes"] = "60",
                ["Seed:AdminEmail"] = AdminEmail,
                ["Seed:AdminPassword"] = AdminPassword
            });
        });
    }

    protected override void Dispose(bool disposing)
    {
        base.Dispose(disposing);

        if (!disposing)
        {
            return;
        }

        try
        {
            File.Delete(_databasePath);
        }
        catch (IOException)
        {
        }
    }
}
