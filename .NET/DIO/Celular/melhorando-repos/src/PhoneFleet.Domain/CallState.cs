namespace PhoneFleet.Domain;

/// <summary>Estados da chamada: Idle -> Ringing -> InCall -> Idle (Ringing tambem volta a Idle sem atender).</summary>
public enum CallState
{
    Idle,
    Ringing,
    InCall
}

public enum CallDirection
{
    Outgoing,
    Incoming
}

public enum CallOutcome
{
    Completed,
    Unanswered
}

public sealed record CallRecord(
    CallDirection Direction,
    PhoneNumber Peer,
    DateTimeOffset StartedAt,
    CallOutcome Outcome,
    TimeSpan Duration);
