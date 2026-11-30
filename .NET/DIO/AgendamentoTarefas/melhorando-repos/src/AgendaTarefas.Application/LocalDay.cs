namespace AgendaTarefas.Application;

/// <summary>Converte um dia do calendário local em um intervalo UTC.</summary>
public static class LocalDay
{
    /// <summary>Retorna o intervalo semiaberto [início, fim) em UTC do dia informado no fuso indicado.</summary>
    public static (DateTimeOffset StartUtc, DateTimeOffset EndUtc) ToUtcRange(DateOnly day, TimeZoneInfo timeZone) =>
        (StartOfDayUtc(day, timeZone), StartOfDayUtc(day.AddDays(1), timeZone));

    private static DateTimeOffset StartOfDayUtc(DateOnly day, TimeZoneInfo timeZone)
    {
        var local = day.ToDateTime(TimeOnly.MinValue, DateTimeKind.Unspecified);

        // Meia-noite inexistente (início do horário de verão) avança até o primeiro horário válido.
        while (timeZone.IsInvalidTime(local))
            local = local.AddMinutes(1);

        return new DateTimeOffset(local, timeZone.GetUtcOffset(local)).ToUniversalTime();
    }
}
