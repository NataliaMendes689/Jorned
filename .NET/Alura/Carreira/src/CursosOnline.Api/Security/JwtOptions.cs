using System.Text;

namespace CursosOnline.Api.Security;

public class JwtOptions
{
    public const string SectionName = "Jwt";

    public string Key { get; set; } = string.Empty;
    public string Issuer { get; set; } = string.Empty;
    public string Audience { get; set; } = string.Empty;
    public int ExpiresMinutes { get; set; } = 60;
    public int RefreshExpiresDays { get; set; } = 7;

    public void Validate()
    {
        if (string.IsNullOrWhiteSpace(Key))
        {
            throw new InvalidOperationException("Jwt:Key nao configurada. Use dotnet user-secrets ou variavel de ambiente.");
        }

        if (Encoding.UTF8.GetByteCount(Key) < 32)
        {
            throw new InvalidOperationException("Jwt:Key precisa de no minimo 32 bytes para assinar em HS256.");
        }

        if (string.IsNullOrWhiteSpace(Issuer) || string.IsNullOrWhiteSpace(Audience))
        {
            throw new InvalidOperationException("Jwt:Issuer e Jwt:Audience precisam estar configuradas.");
        }
    }
}
