using System.Text.RegularExpressions;

namespace ParkingSystem.Domain;

public enum PlateFormat
{
    Legacy,
    Mercosul
}

public readonly partial record struct LicensePlate
{
    public string Value { get; }
    public PlateFormat Format { get; }

    private LicensePlate(string value, PlateFormat format)
    {
        Value = value;
        Format = format;
    }

    public static LicensePlate Parse(string rawPlate)
    {
        if (!TryParse(rawPlate, out var plate))
        {
            throw new FormatException(
                "Placa invalida. Use o padrao antigo (ABC-1234) ou Mercosul (ABC1D23).");
        }

        return plate;
    }

    public static bool TryParse(string? rawPlate, out LicensePlate plate)
    {
        plate = default;
        if (string.IsNullOrWhiteSpace(rawPlate))
        {
            return false;
        }

        string normalized = rawPlate.Trim()
            .Replace("-", string.Empty, StringComparison.Ordinal)
            .Replace(" ", string.Empty, StringComparison.Ordinal)
            .ToUpperInvariant();

        if (MercosulRegex().IsMatch(normalized))
        {
            plate = new LicensePlate(normalized, PlateFormat.Mercosul);
            return true;
        }

        if (LegacyRegex().IsMatch(normalized))
        {
            plate = new LicensePlate(normalized, PlateFormat.Legacy);
            return true;
        }

        return false;
    }

    public string ToFormattedString() =>
        Format == PlateFormat.Legacy
            ? $"{Value[..3]}-{Value[3..]}"
            : Value;

    public override string ToString() => Value;

    [GeneratedRegex("^[A-Z]{3}[0-9][A-Z][0-9]{2}$", RegexOptions.Compiled)]
    private static partial Regex MercosulRegex();

    [GeneratedRegex("^[A-Z]{3}[0-9]{4}$", RegexOptions.Compiled)]
    private static partial Regex LegacyRegex();
}
