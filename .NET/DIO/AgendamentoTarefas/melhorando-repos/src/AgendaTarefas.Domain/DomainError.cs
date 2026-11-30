namespace AgendaTarefas.Domain;

/// <summary>Natureza do erro: dado inválido ou estado incompatível com a operação.</summary>
public enum DomainErrorKind
{
    Validation,
    Conflict
}

/// <summary>Erro de regra de negócio com código estável para os clientes.</summary>
public sealed record DomainError(string Code, string Message, DomainErrorKind Kind);

/// <summary>Exceção que transporta um <see cref="DomainError"/>.</summary>
public sealed class DomainException(DomainError error) : Exception(error.Message)
{
    public DomainError Error { get; } = error;
}

/// <summary>Catálogo de erros do agregado <see cref="TaskItem"/>.</summary>
public static class TaskErrors
{
    public static readonly DomainError TitleRequired =
        new("task.title_required", "O título é obrigatório.", DomainErrorKind.Validation);

    public static readonly DomainError TitleTooLong =
        new("task.title_too_long", $"O título deve ter no máximo {TaskItem.TitleMaxLength} caracteres.", DomainErrorKind.Validation);

    public static readonly DomainError DescriptionTooLong =
        new("task.description_too_long", $"A descrição deve ter no máximo {TaskItem.DescriptionMaxLength} caracteres.", DomainErrorKind.Validation);

    public static readonly DomainError DueDateRequired =
        new("task.due_date_required", "A data da tarefa é obrigatória.", DomainErrorKind.Validation);

    public static readonly DomainError AlreadyCompleted =
        new("task.already_completed", "A tarefa já está concluída.", DomainErrorKind.Conflict);

    public static readonly DomainError NotCompleted =
        new("task.not_completed", "Somente tarefas concluídas podem ser reabertas.", DomainErrorKind.Conflict);
}
