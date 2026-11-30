using Microsoft.Extensions.Time.Testing;
using RhCadastro.Domain;

namespace RhCadastro.UnitTests;

public sealed class EmployeeTests
{
    private readonly FakeTimeProvider _clock = new(Samples.Now);

    [Fact]
    public void Create_normalizes_fields_and_uses_clock()
    {
        var e = Employee.Create(Samples.Data(name: "  Fulano Ficticio ", email: " Fulano.Ficticio@Example.COM ", department: " recursos   humanos "), _clock);

        Assert.Equal("Fulano Ficticio", e.Name);
        Assert.Equal("fulano.ficticio@example.com", e.Email.Value);
        Assert.Equal("RECURSOS HUMANOS", e.Department.Value);
        Assert.Equal(Samples.Now, e.CreatedAt);
        Assert.Equal(Samples.Now, e.UpdatedAt);
        Assert.Equal(7, e.Id.Version);
    }

    [Theory]
    [InlineData(null)]
    [InlineData("")]
    [InlineData("   ")]
    public void Name_is_required(string? name)
    {
        var ex = Assert.Throws<DomainException>(() => Employee.Create(Samples.Data(name: name), _clock));
        Assert.Contains(ex.Errors, e => e.Code == "name.required");
    }

    [Fact]
    public void Name_longer_than_limit_is_rejected()
    {
        var ex = Assert.Throws<DomainException>(() => Employee.Create(Samples.Data(name: new string('a', Employee.NameMaxLength + 1)), _clock));
        Assert.Equal("name.too_long", Assert.Single(ex.Errors).Code);
    }

    [Theory]
    [InlineData("sem-arroba")]
    [InlineData("a@b")]
    [InlineData("Nome <x@example.com>")]
    [InlineData("x@.example.com")]
    public void Invalid_email_is_rejected(string email)
    {
        var ex = Assert.Throws<DomainException>(() => Employee.Create(Samples.Data(email: email), _clock));
        Assert.Equal("email.invalid", Assert.Single(ex.Errors).Code);
    }

    [Theory]
    [InlineData(0)]
    [InlineData(-1)]
    public void Salary_must_be_positive(decimal salary)
    {
        var ex = Assert.Throws<DomainException>(() => Employee.Create(Samples.Data(salary: salary), _clock));
        Assert.Equal("salary.not_positive", Assert.Single(ex.Errors).Code);
    }

    [Fact]
    public void Salary_with_more_than_two_decimals_is_rejected()
    {
        var ex = Assert.Throws<DomainException>(() => Employee.Create(Samples.Data(salary: 1000.005m), _clock));
        Assert.Equal("salary.precision", Assert.Single(ex.Errors).Code);
    }

    [Fact]
    public void Admission_in_the_future_is_rejected_but_today_is_accepted()
    {
        var today = DateOnly.FromDateTime(Samples.Now.UtcDateTime);

        var ex = Assert.Throws<DomainException>(() => Employee.Create(Samples.Data(admission: today.AddDays(1)), _clock));
        Assert.Equal("admission.future", Assert.Single(ex.Errors).Code);
        Assert.Equal(today, Employee.Create(Samples.Data(admission: today), _clock).AdmissionDate);
    }

    [Fact]
    public void Admission_uses_local_day_of_the_clock()
    {
        _clock.SetLocalTimeZone(TimeZoneInfo.FindSystemTimeZoneById("America/Sao_Paulo"));
        _clock.SetUtcNow(new DateTimeOffset(2026, 12, 1, 1, 0, 0, TimeSpan.Zero));

        Assert.Throws<DomainException>(() => Employee.Create(Samples.Data(admission: new DateOnly(2026, 12, 1)), _clock));
    }

    [Theory]
    [InlineData("12a4")]
    [InlineData("12345678901")]
    public void Extension_must_be_digits(string extension)
    {
        var ex = Assert.Throws<DomainException>(() => Employee.Create(Samples.Data(extension: extension), _clock));
        Assert.Equal("ramal", Assert.Single(ex.Errors).Field);
    }

    [Fact]
    public void All_errors_are_reported_together()
    {
        var ex = Assert.Throws<DomainException>(() => Employee.Create(Samples.Data(name: "", email: "x", department: "", salary: 0), _clock));

        Assert.Equal(["nome", "emailProfissional", "departamento", "salario"], ex.Errors.Select(e => e.Field).ToArray());
    }

    [Fact]
    public void Update_returns_only_changed_fields()
    {
        var e = Employee.Create(Samples.Data(), _clock);
        _clock.Advance(TimeSpan.FromHours(1));

        var changes = e.Update(Samples.Data(salary: 5000m, department: "financeiro"), _clock);

        Assert.Equal(2, changes.Count);
        Assert.Contains(new FieldChange("departamento", "TI", "FINANCEIRO"), changes);
        Assert.Contains(new FieldChange("salario", "4500.50", "5000.00"), changes);
        Assert.Equal(Samples.Now.AddHours(1), e.UpdatedAt);
    }

    [Fact]
    public void Update_without_changes_keeps_timestamp()
    {
        var e = Employee.Create(Samples.Data(), _clock);
        _clock.Advance(TimeSpan.FromHours(1));

        Assert.Empty(e.Update(Samples.Data(email: "FULANO.FICTICIO@EXAMPLE.COM"), _clock));
        Assert.Equal(Samples.Now, e.UpdatedAt);
    }

    [Fact]
    public void Invalid_update_leaves_state_untouched()
    {
        var e = Employee.Create(Samples.Data(), _clock);

        Assert.Throws<DomainException>(() => e.Update(Samples.Data(name: "Outro Nome", salary: -5), _clock));
        Assert.Equal("Fulano Ficticio", e.Name);
        Assert.Equal(4500.50m, e.Salary);
    }

    [Fact]
    public void Clearing_optional_fields_is_tracked_in_diff()
    {
        var e = Employee.Create(Samples.Data(), _clock);

        var changes = e.Update(Samples.Data(extension: " ", address: null), _clock);

        Assert.Contains(new FieldChange("ramal", "1234", null), changes);
        Assert.Contains(new FieldChange("endereco", "Rua Exemplo, 100", null), changes);
        Assert.Null(e.Extension);
    }
}

public sealed class ValueObjectTests
{
    [Fact]
    public void Department_is_case_and_space_insensitive()
    {
        Assert.Equal(Department.Create("Recursos  Humanos"), Department.Create(" RECURSOS HUMANOS "));
    }

    [Theory]
    [InlineData("TI!")]
    [InlineData("-TI")]
    public void Department_rejects_invalid_characters(string value)
    {
        Assert.Equal("department.invalid", Assert.Single(Assert.Throws<DomainException>(() => Department.Create(value)).Errors).Code);
    }

    [Fact]
    public void Department_rejects_too_long_names()
    {
        Assert.Throws<DomainException>(() => Department.Create(new string('A', Department.MaxLength + 1)));
    }

    [Fact]
    public void Email_is_stored_lowercase()
    {
        Assert.Equal("ciclana@example.com", EmailAddress.Create("Ciclana@Example.com").Value);
    }
}
