using System.Globalization;

namespace RhCadastro.Domain;

/// <summary>Dados de entrada do agregado, já convertidos para tipos primitivos.</summary>
public sealed record EmployeeData(
    string? Name,
    string? Address,
    string? Extension,
    string? Email,
    string? Department,
    decimal Salary,
    DateOnly AdmissionDate);

/// <summary>Alteração de um campo, com os valores formatados de forma invariante.</summary>
public sealed record FieldChange(string Field, string? OldValue, string? NewValue);

/// <summary>Fotografia imutável do funcionário, usada no log de auditoria.</summary>
public sealed record EmployeeSnapshot(
    Guid Id,
    string Name,
    string? Address,
    string? Extension,
    string Email,
    string Department,
    decimal Salary,
    DateOnly AdmissionDate);

/// <summary>Agregado funcionário: garante nome, e-mail, salário, data de admissão e departamento válidos.</summary>
public sealed class Employee
{
    public const int NameMaxLength = 120;
    public const int AddressMaxLength = 200;
    public const int ExtensionMaxLength = 10;
    public const decimal SalaryMax = 9_999_999_999.99m;

    private Employee()
    {
        Name = string.Empty;
        Email = null!;
        Department = null!;
        RowVersion = [];
    }

    public Guid Id { get; private set; }
    public string Name { get; private set; }
    public string? Address { get; private set; }
    public string? Extension { get; private set; }
    public EmailAddress Email { get; private set; }
    public Department Department { get; private set; }
    public decimal Salary { get; private set; }
    public DateOnly AdmissionDate { get; private set; }
    public DateTimeOffset CreatedAt { get; private set; }
    public DateTimeOffset UpdatedAt { get; private set; }
    public byte[] RowVersion { get; private set; }

    public static Employee Create(EmployeeData data, TimeProvider clock)
    {
        var now = clock.GetUtcNow();
        var employee = new Employee { Id = Guid.CreateVersion7(now), CreatedAt = now, UpdatedAt = now };
        employee.Apply(data, clock);
        return employee;
    }

    /// <summary>Aplica os novos dados e devolve somente os campos que mudaram.</summary>
    public IReadOnlyList<FieldChange> Update(EmployeeData data, TimeProvider clock)
    {
        var before = ToSnapshot();
        Apply(data, clock);
        var changes = Diff(before, ToSnapshot());
        if (changes.Count > 0)
            UpdatedAt = clock.GetUtcNow();
        return changes;
    }

    public EmployeeSnapshot ToSnapshot() =>
        new(Id, Name, Address, Extension, Email.Value, Department.Value, Salary, AdmissionDate);

    public static IReadOnlyList<FieldChange> Diff(EmployeeSnapshot before, EmployeeSnapshot after)
    {
        var changes = new List<FieldChange>();
        Compare("nome", before.Name, after.Name);
        Compare("endereco", before.Address, after.Address);
        Compare("ramal", before.Extension, after.Extension);
        Compare("emailProfissional", before.Email, after.Email);
        Compare("departamento", before.Department, after.Department);
        Compare("salario", Format(before.Salary), Format(after.Salary));
        Compare("dataAdmissao", Format(before.AdmissionDate), Format(after.AdmissionDate));
        return changes;

        void Compare(string field, string? oldValue, string? newValue)
        {
            if (!string.Equals(oldValue, newValue, StringComparison.Ordinal))
                changes.Add(new FieldChange(field, oldValue, newValue));
        }
    }

    private static string Format(decimal value) => value.ToString("0.00", CultureInfo.InvariantCulture);

    private static string Format(DateOnly value) => value.ToString("yyyy-MM-dd", CultureInfo.InvariantCulture);

    /// <summary>Valida todos os campos e lança <see cref="DomainException"/> com todos os erros encontrados.</summary>
    private void Apply(EmployeeData data, TimeProvider clock)
    {
        var errors = new List<DomainError>();

        var name = Normalize(data.Name);
        if (name is null)
            errors.Add(new("nome", "name.required", "O nome é obrigatório."));
        else if (name.Length > NameMaxLength)
            errors.Add(new("nome", "name.too_long", $"O nome deve ter no máximo {NameMaxLength} caracteres."));

        var address = Normalize(data.Address);
        if (address?.Length > AddressMaxLength)
            errors.Add(new("endereco", "address.too_long", $"O endereço deve ter no máximo {AddressMaxLength} caracteres."));

        var extension = Normalize(data.Extension);
        if (extension is not null && (extension.Length > ExtensionMaxLength || !extension.All(char.IsAsciiDigit)))
            errors.Add(new("ramal", "extension.invalid", $"O ramal deve ter apenas dígitos (até {ExtensionMaxLength})."));

        var email = Capture(() => EmailAddress.Create(data.Email), errors);
        var department = Capture(() => Department.Create(data.Department), errors);

        if (data.Salary <= 0)
            errors.Add(new("salario", "salary.not_positive", "O salário deve ser maior que zero."));
        else if (data.Salary > SalaryMax || decimal.Round(data.Salary, 2) != data.Salary)
            errors.Add(new("salario", "salary.precision", "O salário aceita no máximo 2 casas decimais e 12 dígitos."));

        var today = DateOnly.FromDateTime(clock.GetLocalNow().DateTime);
        if (data.AdmissionDate > today)
            errors.Add(new("dataAdmissao", "admission.future", "A data de admissão não pode estar no futuro."));

        if (errors.Count > 0)
            throw new DomainException(errors);

        Name = name!;
        Address = address;
        Extension = extension;
        Email = email!;
        Department = department!;
        Salary = data.Salary;
        AdmissionDate = data.AdmissionDate;
    }

    private static T? Capture<T>(Func<T> create, List<DomainError> errors) where T : class
    {
        try
        {
            return create();
        }
        catch (DomainException ex)
        {
            errors.AddRange(ex.Errors);
            return null;
        }
    }

    private static string? Normalize(string? value)
    {
        var trimmed = value?.Trim();
        return string.IsNullOrEmpty(trimmed) ? null : trimmed;
    }
}
