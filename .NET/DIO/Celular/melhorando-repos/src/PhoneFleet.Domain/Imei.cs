using System.Text.RegularExpressions;

namespace PhoneFleet.Domain;

/// <summary>IMEI de 15 digitos validado pelo algoritmo de Luhn. Invariante: instancias criadas sao sempre validas.</summary>
public readonly partial record struct Imei
{
    public string Value { get; }

    private Imei(string value) => Value = value;

    public static Imei Parse(string? raw) =>
        TryParse(raw, out Imei imei) ? imei : throw new InvalidImeiException(raw ?? string.Empty);

    public static bool TryParse(string? raw, out Imei imei)
    {
        imei = default;
        if (string.IsNullOrWhiteSpace(raw))
        {
            return false;
        }

        string digits = raw.Replace("-", string.Empty).Replace(" ", string.Empty);
        if (!FifteenDigits().IsMatch(digits) || !PassesLuhn(digits))
        {
            return false;
        }

        imei = new Imei(digits);
        return true;
    }

    public override string ToString() => Value;

    private static bool PassesLuhn(string digits)
    {
        int sum = 0;
        for (int i = 0; i < digits.Length; i++)
        {
            int d = digits[digits.Length - 1 - i] - '0';
            if (i % 2 == 1)
            {
                d *= 2;
                if (d > 9)
                {
                    d -= 9;
                }
            }

            sum += d;
        }

        return sum % 10 == 0;
    }

    [GeneratedRegex(@"^\d{15}$")]
    private static partial Regex FifteenDigits();
}
