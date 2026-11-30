using HotelBooking.Domain;
using Xunit;

namespace HotelBooking.Tests;

public class GuestDocumentTests
{
    [Theory]
    [InlineData("52998224725", "529.982.247-25")]
    [InlineData("529.982.247-25", "529.982.247-25")]
    [InlineData("123.456.789-09", "123.456.789-09")]
    [InlineData("98765432100", "987.654.321-00")]
    public void Parse_DeveValidarEFormatarCpfValido(string raw, string expectedFormatted)
    {
        GuestDocument document = GuestDocument.Parse(raw);

        Assert.Equal(DocumentType.Cpf, document.Type);
        Assert.Equal(expectedFormatted, document.ToFormattedString());
    }

    [Theory]
    [InlineData("ab123456", "AB123456")]
    [InlineData("  br998877  ", "BR998877")]
    public void Parse_DeveValidarPassaporteAlfanumerico(string raw, string expected)
    {
        GuestDocument document = GuestDocument.Parse(raw);

        Assert.Equal(DocumentType.Passport, document.Type);
        Assert.Equal(expected, document.ToFormattedString());
    }

    [Theory]
    [InlineData("")]
    [InlineData("   ")]
    [InlineData("11111111111")]
    [InlineData("000.000.000-00")]
    [InlineData("52998224726")]
    [InlineData("12345")]
    [InlineData("AB-12345")]
    public void TryParse_DeveRejeitarDocumentosInvalidos(string raw)
    {
        bool ok = GuestDocument.TryParse(raw, out _);

        Assert.False(ok);
        Assert.Throws<FormatException>(() => GuestDocument.Parse(raw));
    }
}
