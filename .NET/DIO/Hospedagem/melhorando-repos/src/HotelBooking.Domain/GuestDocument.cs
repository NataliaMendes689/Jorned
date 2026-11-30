using System.Text.RegularExpressions;

namespace HotelBooking.Domain;

public enum DocumentType
{
    Cpf,
    Passport
}

public readonly partial record struct GuestDocument
{
    public string Value { get; }
    public DocumentType Type { get; }

    private GuestDocument(string value, DocumentType type)
    {
        Value = value;
        Type = type;
    }

    public static GuestDocument Parse(string rawDocument)
    {
        if (!TryParse(rawDocument, out GuestDocument document))
        {
            throw new FormatException(
                "Documento invalido. Informe um CPF valido (000.000.000-00) ou Passaporte alfanumerico (6 a 12 caracteres).");
        }

        return document;
    }

    public static bool TryParse(string? rawDocument, out GuestDocument document)
    {
        document = default;
        if (string.IsNullOrWhiteSpace(rawDocument))
        {
            return false;
        }

        string trimmed = rawDocument.Trim().ToUpperInvariant();
        string cpfCandidate = trimmed
            .Replace(".", string.Empty, StringComparison.Ordinal)
            .Replace("-", string.Empty, StringComparison.Ordinal)
            .Replace(" ", string.Empty, StringComparison.Ordinal);

        if (CpfDigitsRegex().IsMatch(cpfCandidate))
        {
            if (!IsValidCpf(cpfCandidate))
            {
                return false;
            }

            document = new GuestDocument(cpfCandidate, DocumentType.Cpf);
            return true;
        }

        if (PassportRegex().IsMatch(trimmed))
        {
            document = new GuestDocument(trimmed, DocumentType.Passport);
            return true;
        }

        return false;
    }

    public string ToFormattedString() =>
        Type == DocumentType.Cpf
            ? $"{Value[..3]}.{Value[3..6]}.{Value[6..9]}-{Value[9..]}"
            : Value;

    public override string ToString() => ToFormattedString();

    private static bool IsValidCpf(string digits)
    {
        if (digits.Distinct().Count() == 1)
        {
            return false;
        }

        int firstDigit = ComputeCheckDigit(digits, length: 9, startWeight: 10);
        if (digits[9] - '0' != firstDigit)
        {
            return false;
        }

        int secondDigit = ComputeCheckDigit(digits, length: 10, startWeight: 11);
        return digits[10] - '0' == secondDigit;
    }

    private static int ComputeCheckDigit(string digits, int length, int startWeight)
    {
        int sum = 0;
        for (int i = 0; i < length; i++)
        {
            sum += (digits[i] - '0') * (startWeight - i);
        }

        int remainder = sum % 11;
        return remainder < 2 ? 0 : 11 - remainder;
    }

    [GeneratedRegex(@"^\d{11}$", RegexOptions.Compiled)]
    private static partial Regex CpfDigitsRegex();

    [GeneratedRegex("^[A-Z0-9]{6,12}$", RegexOptions.Compiled)]
    private static partial Regex PassportRegex();
}
