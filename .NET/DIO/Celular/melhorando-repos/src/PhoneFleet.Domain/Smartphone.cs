namespace PhoneFleet.Domain;

/// <summary>
/// Abstracao de um celular. <see cref="InstallApp"/> e um template method: a sequencia
/// (loja -> duplicidade -> armazenamento -> registro) e fixa; marca, loja e reserva do sistema variam nas subclasses.
/// A chamada segue a maquina de estados <see cref="CallState"/>.
/// </summary>
public abstract class Smartphone
{
    private readonly TimeProvider clock;
    private readonly List<AppPackage> installedApps = [];
    private readonly List<CallRecord> callLog = [];

    private PhoneNumber? peer;
    private CallDirection direction;
    private DateTimeOffset callStartedAt;
    private DateTimeOffset? callAnsweredAt;

    protected Smartphone(PhoneNumber number, string model, Imei imei, int storageGb, TimeProvider clock)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(model);
        ArgumentOutOfRangeException.ThrowIfNegativeOrZero(storageGb);
        ArgumentNullException.ThrowIfNull(clock);

        Number = number;
        Model = model.Trim();
        Imei = imei;
        StorageGb = storageGb;
        this.clock = clock;
    }

    public PhoneNumber Number { get; }

    public string Model { get; }

    public Imei Imei { get; }

    public int StorageGb { get; }

    public CallState CallState { get; private set; } = CallState.Idle;

    public abstract string Brand { get; }

    public abstract IAppStore Store { get; }

    protected abstract int SystemReservedMb { get; }

    public IReadOnlyList<AppPackage> InstalledApps => installedApps;

    public IReadOnlyList<CallRecord> CallLog => callLog;

    public int FreeStorageMb => (StorageGb * 1024) - SystemReservedMb - installedApps.Sum(a => a.SizeMb);

    public string InstallApp(AppPackage app)
    {
        ArgumentNullException.ThrowIfNull(app);

        Store.EnsureAllowed(app);

        if (installedApps.Any(a => string.Equals(a.Name, app.Name, StringComparison.OrdinalIgnoreCase)))
        {
            throw new AppAlreadyInstalledException(app.Name);
        }

        if (app.SizeMb > FreeStorageMb)
        {
            throw new InsufficientStorageException(app.Name, app.SizeMb, FreeStorageMb);
        }

        installedApps.Add(app);
        return Store.DescribeInstallation(app, this);
    }

    public void UninstallApp(string appName)
    {
        int removed = installedApps.RemoveAll(a => string.Equals(a.Name, appName, StringComparison.OrdinalIgnoreCase));
        if (removed == 0)
        {
            throw new AppNotInstalledException(appName);
        }
    }

    public void Dial(PhoneNumber target) => BeginCall(target, CallDirection.Outgoing, nameof(Dial));

    public void ReceiveCall(PhoneNumber caller) => BeginCall(caller, CallDirection.Incoming, nameof(ReceiveCall));

    public void Answer()
    {
        if (CallState != CallState.Ringing)
        {
            throw new InvalidCallTransitionException(CallState, nameof(Answer));
        }

        callAnsweredAt = clock.GetUtcNow();
        CallState = CallState.InCall;
    }

    public CallRecord HangUp()
    {
        if (CallState == CallState.Idle || peer is not { } other)
        {
            throw new InvalidCallTransitionException(CallState, nameof(HangUp));
        }

        DateTimeOffset now = clock.GetUtcNow();
        bool answered = callAnsweredAt is not null;
        var record = new CallRecord(
            direction,
            other,
            callStartedAt,
            answered ? CallOutcome.Completed : CallOutcome.Unanswered,
            answered ? now - callAnsweredAt!.Value : TimeSpan.Zero);

        callLog.Add(record);
        peer = null;
        callAnsweredAt = null;
        CallState = CallState.Idle;
        return record;
    }

    private void BeginCall(PhoneNumber other, CallDirection callDirection, string action)
    {
        if (CallState != CallState.Idle)
        {
            throw new InvalidCallTransitionException(CallState, action);
        }

        peer = other;
        direction = callDirection;
        callStartedAt = clock.GetUtcNow();
        callAnsweredAt = null;
        CallState = CallState.Ringing;
    }
}
