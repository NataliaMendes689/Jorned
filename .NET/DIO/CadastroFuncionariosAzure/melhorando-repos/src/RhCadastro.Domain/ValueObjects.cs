using System.Globalization;
using System.Net.Mail;
using System.Text.RegularExpressions;

namespace RhCadastro.Domain;

/// <summary>Departamento normalizado em maiúsculas (ex.: "TI", "RECURSOS HUMANOS").</summary>
public sealed partial record Department
{
    public const int MaxLength = 60;

    private Department(string value) => Value = value;

    public string Value { get; }

    public static Department Create(string? value)
    {
        var normalized = string.Join(' ', (value ?? string.Empty).Split(' ', StringSplitOptions.RemoveEmptyEntries))
            .ToUpper(CultureInfo.InvariantCulture);

        if (normalized.Length == 0)
            throw new DomainException("departamento", "department.required", "O departamento é obrigatório.");
        if (normalized.Length > MaxLength)
            throw new DomainException("departamento", "department.too_long", $"O departamento deve ter no máximo {MaxLength} caracteres.");
        if (!Allowed().IsMatch(normalized))
            throw new DomainException("departamento", "department.invalid", "O departamento aceita apenas letras, números, espaço e hífen.");

        return new Department(normalized);
    }

    public override string ToString() => Value;

    [GeneratedRegex(@"^[\p{L}\p{N}][\p{L}\p{N} \-]*$")]
    private static partial Regex Allowed();
}

/// <summary>E-mail profissional válido, armazenado em minúsculas.</summary>
public sealed record EmailAddress
{
    public const int MaxLength = 254;

    private EmailAddress(string value) => Value = value;

    public string Value { get; }

    public static EmailAddress Create(string? value)
    {
        var trimmed = (value ?? string.Empty).Trim().ToLowerInvariant();
        if (trimmed.Length == 0)
            throw new DomainException("emailProfissional", "email.required", "O e-mail profissional é obrigatório.");
        if (trimmed.Length > MaxLength || !IsValid(trimmed))
            throw new DomainException("emailProfissional", "email.invalid", "O e-mail profissional é inválido.");

        return new EmailAddress(trimmed);
    }

    public override string ToString() => Value;

    private static bool IsValid(string candidate)
    {
        if (!MailAddress.TryCreate(candidate, out var parsed) || parsed.Address != candidate)
            return false;

        var host = parsed.Host;
        return host.Contains('.') && !host.StartsWith('.') && !host.EndsWith('.');
    }
}
