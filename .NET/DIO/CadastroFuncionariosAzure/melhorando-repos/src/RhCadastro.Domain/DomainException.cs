namespace RhCadastro.Domain;

/// <summary>Erro de regra de negócio associado a um campo, com código estável.</summary>
public sealed record DomainError(string Field, string Code, string Message);

/// <summary>Uma ou mais invariantes do domínio foram violadas.</summary>
public sealed class DomainException : Exception
{
    public DomainException(string field, string code, string message)
        : this([new DomainError(field, code, message)])
    {
    }

    public DomainException(IReadOnlyList<DomainError> errors)
        : base(errors.Count > 0 ? errors[0].Message : "Regra de negócio violada.")
    {
        Errors = errors;
    }

    public IReadOnlyList<DomainError> Errors { get; }
}
