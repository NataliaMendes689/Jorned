using ParkingSystem.Domain;
using Xunit;

namespace ParkingSystem.Tests;

public class LicensePlateTests
{
    [Theory]
    [InlineData("abc1d23", "ABC1D23", PlateFormat.Mercosul, "ABC1D23")]
    [InlineData(" BRA2E19 ", "BRA2E19", PlateFormat.Mercosul, "BRA2E19")]
    [InlineData("abc-1234", "ABC1234", PlateFormat.Legacy, "ABC-1234")]
    [InlineData("XYZ 9876", "XYZ9876", PlateFormat.Legacy, "XYZ-9876")]
    public void Parse_DeveNormalizarEIdentificarFormatoValido(
        string input,
        string expectedValue,
        PlateFormat expectedFormat,
        string expectedFormatted)
    {
        LicensePlate plate = LicensePlate.Parse(input);

        Assert.Equal(expectedValue, plate.Value);
        Assert.Equal(expectedFormat, plate.Format);
        Assert.Equal(expectedFormatted, plate.ToFormattedString());
    }

    [Theory]
    [InlineData("")]
    [InlineData("   ")]
    [InlineData("1234567")]
    [InlineData("AB1234")]
    [InlineData("ABCD123")]
    [InlineData("ABC12D3")]
    public void TryParse_DeveRejeitarPlacasInvalidas(string raw)
    {
        bool parsed = LicensePlate.TryParse(raw, out _);
        Assert.False(parsed);
        Assert.Throws<FormatException>(() => LicensePlate.Parse(raw));
    }
}
