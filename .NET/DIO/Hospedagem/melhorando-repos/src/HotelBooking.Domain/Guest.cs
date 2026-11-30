namespace HotelBooking.Domain;

public sealed record Guest
{
    public string FirstName { get; }
    public string LastName { get; }
    public GuestDocument Document { get; }
    public string FullName { get; }

    public Guest(string firstName, string lastName, GuestDocument document)
    {
        if (string.IsNullOrWhiteSpace(firstName))
        {
            throw new ArgumentException("Nome do hospede obrigatorio.", nameof(firstName));
        }

        if (string.IsNullOrWhiteSpace(lastName))
        {
            throw new ArgumentException("Sobrenome do hospede obrigatorio.", nameof(lastName));
        }

        if (string.IsNullOrEmpty(document.Value))
        {
            throw new ArgumentException("Documento do hospede obrigatorio.", nameof(document));
        }

        FirstName = firstName.Trim();
        LastName = lastName.Trim();
        Document = document;
        FullName = $"{FirstName} {LastName}".ToUpperInvariant();
    }
}
