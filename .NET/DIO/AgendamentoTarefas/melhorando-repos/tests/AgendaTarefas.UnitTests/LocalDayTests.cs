using AgendaTarefas.Application;

namespace AgendaTarefas.UnitTests;

public class LocalDayTests
{
    [Fact]
    public void Sao_Paulo_day_starts_at_03_utc()
    {
        var zone = TimeZoneInfo.FindSystemTimeZoneById("America/Sao_Paulo");

        var (start, end) = LocalDay.ToUtcRange(new DateOnly(2026, 11, 30), zone);

        Assert.Equal(new DateTimeOffset(2026, 11, 30, 3, 0, 0, TimeSpan.Zero), start);
        Assert.Equal(new DateTimeOffset(2026, 12, 1, 3, 0, 0, TimeSpan.Zero), end);
    }

    [Fact]
    public void Utc_day_matches_calendar_day()
    {
        var (start, end) = LocalDay.ToUtcRange(new DateOnly(2026, 1, 15), TimeZoneInfo.Utc);

        Assert.Equal(new DateTimeOffset(2026, 1, 15, 0, 0, 0, TimeSpan.Zero), start);
        Assert.Equal(TimeSpan.FromDays(1), end - start);
    }

    [Fact]
    public void Day_when_daylight_saving_starts_has_23_hours()
    {
        var zone = TimeZoneInfo.FindSystemTimeZoneById("America/New_York");

        var (start, end) = LocalDay.ToUtcRange(new DateOnly(2026, 3, 8), zone);

        Assert.Equal(new DateTimeOffset(2026, 3, 8, 5, 0, 0, TimeSpan.Zero), start);
        Assert.Equal(TimeSpan.FromHours(23), end - start);
    }

    [Fact]
    public void Day_when_daylight_saving_ends_has_25_hours()
    {
        var zone = TimeZoneInfo.FindSystemTimeZoneById("America/New_York");

        var (start, end) = LocalDay.ToUtcRange(new DateOnly(2026, 11, 1), zone);

        Assert.Equal(TimeSpan.FromHours(25), end - start);
    }
}
