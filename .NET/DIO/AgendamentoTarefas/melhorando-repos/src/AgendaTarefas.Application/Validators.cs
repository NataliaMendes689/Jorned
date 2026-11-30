using System.Globalization;
using AgendaTarefas.Domain;
using FluentValidation;

namespace AgendaTarefas.Application;

/// <summary>Regras dos campos editáveis, alinhadas às invariantes do domínio.</summary>
public sealed class TaskDetailsValidator<T> : AbstractValidator<T> where T : ITaskDetails
{
    public TaskDetailsValidator()
    {
        RuleFor(x => x.Title)
            .Cascade(CascadeMode.Stop)
            .Must(t => !string.IsNullOrWhiteSpace(t)).WithMessage(TaskErrors.TitleRequired.Message).WithErrorCode(TaskErrors.TitleRequired.Code)
            .Must(t => t!.Trim().Length <= TaskItem.TitleMaxLength).WithMessage(TaskErrors.TitleTooLong.Message).WithErrorCode(TaskErrors.TitleTooLong.Code);

        RuleFor(x => x.Description)
            .Must(d => d is null || d.Trim().Length <= TaskItem.DescriptionMaxLength)
            .WithMessage(TaskErrors.DescriptionTooLong.Message).WithErrorCode(TaskErrors.DescriptionTooLong.Code);

        RuleFor(x => x.DueAt)
            .Must(d => d is not null && d.Value != default)
            .WithMessage(TaskErrors.DueDateRequired.Message).WithErrorCode(TaskErrors.DueDateRequired.Code);
    }
}

/// <summary>Regras da listagem.</summary>
public sealed class SearchTasksValidator : AbstractValidator<SearchTasksRequest>
{
    public const int MaxPageSize = 100;

    public SearchTasksValidator()
    {
        RuleFor(x => x.Title).MaximumLength(TaskItem.TitleMaxLength)
            .WithMessage($"O filtro de título deve ter no máximo {TaskItem.TitleMaxLength} caracteres.");
        RuleFor(x => x.Date).Must(d => d is null || TryParseDate(d, out _)).WithMessage("Use o formato yyyy-MM-dd.");
        RuleFor(x => x.Status).Must(s => s is null || TryParseStatus(s, out _)).WithMessage("Valores aceitos: Pending, Done.");
        RuleFor(x => x.Page).GreaterThanOrEqualTo(1).WithMessage("A página deve ser maior ou igual a 1.");
        RuleFor(x => x.PageSize).InclusiveBetween(1, MaxPageSize).WithMessage($"O tamanho da página deve estar entre 1 e {MaxPageSize}.");
        RuleFor(x => x.SortBy).Must(s => s is null || TryParseSort(s, out _)).WithMessage("Valores aceitos: dueAt, title, createdAt.");
        RuleFor(x => x.SortDirection)
            .Must(s => s is null || s.Equals("asc", StringComparison.OrdinalIgnoreCase) || s.Equals("desc", StringComparison.OrdinalIgnoreCase))
            .WithMessage("Valores aceitos: asc, desc.");
    }

    internal static bool TryParseDate(string value, out DateOnly date) =>
        DateOnly.TryParseExact(value, "yyyy-MM-dd", CultureInfo.InvariantCulture, DateTimeStyles.None, out date);

    internal static bool TryParseStatus(string value, out TaskItemStatus status) => TryParseName(value, out status);

    internal static bool TryParseSort(string value, out TaskSortField field) => TryParseName(value, out field);

    /// <summary>Aceita apenas nomes do enum (sem diferenciar maiúsculas), nunca valores numéricos.</summary>
    private static bool TryParseName<TEnum>(string value, out TEnum result) where TEnum : struct, Enum
    {
        result = default;
        return !int.TryParse(value, out _) && Enum.TryParse(value, ignoreCase: true, out result) && Enum.IsDefined(result);
    }
}
