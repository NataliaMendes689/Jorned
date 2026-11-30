using System.Text.RegularExpressions;

namespace PhoneFleet.Domain;

/// <summary>Numero brasileiro normalizado (DDD + 8 ou 9 digitos), sem formatacao.</summary>
public readonly partial record struct PhoneNumber
{
    public string Value { get; }

    private PhoneNumber(string value) => Value = value;

    public static PhoneNumber Parse(string? raw) =>
        TryParse(raw, out PhoneNumber number) ? number : throw new InvalidPhoneNumberException(raw ?? string.Empty);

    public static bool TryParse(string? raw, out PhoneNumber number)
    {
        number = default;
        if (string.IsNullOrWhiteSpace(raw))
        {
            return false;
        }

        string digits = NonDigits().Replace(raw, string.Empty);
        if (digits.StartsWith("55", StringComparison.Ordinal) && digits.Length is 12 or 13)
        {
            digits = digits[2..];
        }

        if (!BrazilianNumber().IsMatch(digits))
        {
            return false;
        }

        number = new PhoneNumber(digits);
        return true;
    }

    public override string ToString() =>
        Value.Length == 11
            ? $"({Value[..2]}) {Value[2..7]}-{Value[7..]}"
            : $"({Value[..2]}) {Value[2..6]}-{Value[6..]}";

    [GeneratedRegex(@"\D")]
    private static partial Regex NonDigits();

    [GeneratedRegex(@"^[1-9]{2}9?\d{8}$")]
    private static partial Regex BrazilianNumber();
}
