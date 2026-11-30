using Xunit;
using PhoneFleet.Domain;

namespace PhoneFleet.Tests;

internal sealed class FakeClock(DateTimeOffset start) : TimeProvider
{
    private DateTimeOffset now = start;

    public void Advance(TimeSpan span) => now += span;

    public override DateTimeOffset GetUtcNow() => now;
}

public class ImeiTests
{
    [Theory]
    [InlineData("356938035643809")]
    [InlineData("35-693803-564380-9")]
    [InlineData("490154203237518")]
    public void Parse_AcceptsValidLuhn(string raw) =>
        Assert.Equal(15, Imei.Parse(raw).Value.Length);

    [Theory]
    [InlineData("356938035643808")]
    [InlineData("12345")]
    [InlineData("35693803564380A")]
    [InlineData("")]
    [InlineData(null)]
    public void Parse_RejectsInvalid(string? raw) =>
        Assert.Throws<InvalidImeiException>(() => Imei.Parse(raw));

    [Fact]
    public void TryParse_ReturnsFalseWithoutThrowing() =>
        Assert.False(Imei.TryParse("000", out _));

    [Fact]
    public void Equality_IsByNormalizedValue() =>
        Assert.Equal(Imei.Parse("356938035643809"), Imei.Parse("35-693803-564380-9"));
}

public class PhoneNumberTests
{
    [Theory]
    [InlineData("11999990001", "(11) 99999-0001")]
    [InlineData("+55 (11) 99999-0001", "(11) 99999-0001")]
    [InlineData("1133334444", "(11) 3333-4444")]
    public void Parse_NormalizesAndFormats(string raw, string formatted) =>
        Assert.Equal(formatted, PhoneNumber.Parse(raw).ToString());

    [Theory]
    [InlineData("123")]
    [InlineData("0099999999")]
    [InlineData("abc")]
    public void Parse_RejectsInvalid(string raw) =>
        Assert.Throws<InvalidPhoneNumberException>(() => PhoneNumber.Parse(raw));
}

public class CallStateMachineTests
{
    private static readonly PhoneNumber Peer = PhoneNumber.Parse("21988880000");

    private static (Smartphone Phone, FakeClock Clock) Build()
    {
        var clock = new FakeClock(new DateTimeOffset(2026, 1, 10, 12, 0, 0, TimeSpan.Zero));
        var phone = new Nokia(PhoneNumber.Parse("11999990001"), "G42", Imei.Parse("356938035643809"), 128, clock);
        return (phone, clock);
    }

    [Fact]
    public void FullOutgoingCall_MeasuresDuration()
    {
        (Smartphone phone, FakeClock clock) = Build();

        phone.Dial(Peer);
        Assert.Equal(CallState.Ringing, phone.CallState);
        phone.Answer();
        clock.Advance(TimeSpan.FromSeconds(90));
        CallRecord record = phone.HangUp();

        Assert.Equal(CallState.Idle, phone.CallState);
        Assert.Equal(CallOutcome.Completed, record.Outcome);
        Assert.Equal(CallDirection.Outgoing, record.Direction);
        Assert.Equal(TimeSpan.FromSeconds(90), record.Duration);
        Assert.Single(phone.CallLog);
    }

    [Fact]
    public void IncomingCallRejected_IsUnanswered()
    {
        (Smartphone phone, _) = Build();

        phone.ReceiveCall(Peer);
        CallRecord record = phone.HangUp();

        Assert.Equal(CallOutcome.Unanswered, record.Outcome);
        Assert.Equal(CallDirection.Incoming, record.Direction);
        Assert.Equal(TimeSpan.Zero, record.Duration);
    }

    [Fact]
    public void Answer_WhenIdle_Throws() =>
        Assert.Throws<InvalidCallTransitionException>(() => Build().Phone.Answer());

    [Fact]
    public void HangUp_WhenIdle_Throws() =>
        Assert.Throws<InvalidCallTransitionException>(() => Build().Phone.HangUp());

    [Fact]
    public void Dial_WhileInCall_Throws()
    {
        (Smartphone phone, _) = Build();
        phone.Dial(Peer);
        phone.Answer();

        Assert.Throws<InvalidCallTransitionException>(() => phone.Dial(Peer));
        Assert.Throws<InvalidCallTransitionException>(() => phone.ReceiveCall(Peer));
    }

    [Fact]
    public void Answer_WhenAlreadyInCall_Throws()
    {
        (Smartphone phone, _) = Build();
        phone.Dial(Peer);
        phone.Answer();

        Assert.Throws<InvalidCallTransitionException>(() => phone.Answer());
    }
}

public class AppInstallationTests
{
    private static readonly Imei SomeImei = Imei.Parse("356938035643809");
    private static readonly PhoneNumber SomeNumber = PhoneNumber.Parse("11999990001");

    [Fact]
    public void Nokia_UsesGooglePlayMessage()
    {
        var phone = new Nokia(SomeNumber, "G42", SomeImei, 128, TimeProvider.System);

        string message = phone.InstallApp(new AppPackage("WhatsApp", 250, AppPlatform.Android));

        Assert.Contains("Google Play Store", message);
        Assert.Contains("WhatsApp", message);
    }

    [Fact]
    public void Iphone_UsesAppStoreMessage()
    {
        var phone = new Iphone(SomeNumber, "15 Pro", SomeImei, 256, TimeProvider.System);

        Assert.Contains("App Store", phone.InstallApp(new AppPackage("WhatsApp", 250, AppPlatform.Ios)));
    }

    [Fact]
    public void Samsung_UsesGalaxyStoreMessage()
    {
        var phone = new Samsung(SomeNumber, "Galaxy S24", SomeImei, 256, TimeProvider.System);

        Assert.Contains("Galaxy Store", phone.InstallApp(new AppPackage("Notas", 100, AppPlatform.Android)));
    }

    [Fact]
    public void AppFromOtherPlatform_IsRejected()
    {
        var phone = new Iphone(SomeNumber, "15 Pro", SomeImei, 256, TimeProvider.System);

        Assert.Throws<UnsupportedPlatformException>(() =>
            phone.InstallApp(new AppPackage("WhatsApp", 250, AppPlatform.Android)));
    }

    [Fact]
    public void DuplicateApp_IsRejectedCaseInsensitive()
    {
        var phone = new Nokia(SomeNumber, "G42", SomeImei, 128, TimeProvider.System);
        phone.InstallApp(new AppPackage("Mapas", 100, AppPlatform.Android));

        Assert.Throws<AppAlreadyInstalledException>(() =>
            phone.InstallApp(new AppPackage("mapas", 100, AppPlatform.Android)));
    }

    [Fact]
    public void InsufficientStorage_IsRejected_AndFreesAfterUninstall()
    {
        var phone = new Nokia(SomeNumber, "C12", SomeImei, 6, TimeProvider.System);
        phone.InstallApp(new AppPackage("Grande", 2000, AppPlatform.Android));
        var next = new AppPackage("Outro", 2000, AppPlatform.Android);

        Assert.Throws<InsufficientStorageException>(() => phone.InstallApp(next));

        phone.UninstallApp("Grande");
        phone.InstallApp(next);
        Assert.Single(phone.InstalledApps);
    }

    [Fact]
    public void StoreSizeLimit_IsRejected()
    {
        var phone = new Iphone(SomeNumber, "15 Pro", SomeImei, 512, TimeProvider.System);

        Assert.Throws<AppRejectedByStoreException>(() =>
            phone.InstallApp(new AppPackage("Gigante", 5000, AppPlatform.Ios)));
    }

    [Fact]
    public void Uninstall_UnknownApp_Throws()
    {
        var phone = new Nokia(SomeNumber, "G42", SomeImei, 128, TimeProvider.System);

        Assert.Throws<AppNotInstalledException>(() => phone.UninstallApp("Nada"));
    }

    [Fact]
    public void AppPackage_RejectsInvalidArguments()
    {
        Assert.Throws<ArgumentException>(() => new AppPackage(" ", 10, AppPlatform.Android));
        Assert.Throws<ArgumentOutOfRangeException>(() => new AppPackage("X", 0, AppPlatform.Android));
    }
}
