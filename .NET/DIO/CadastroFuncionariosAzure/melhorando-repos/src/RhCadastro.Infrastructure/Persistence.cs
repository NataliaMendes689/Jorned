using Microsoft.Data.SqlClient;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Design;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using RhCadastro.Application;
using RhCadastro.Domain;

namespace RhCadastro.Infrastructure;

public sealed class RhDbContext(DbContextOptions<RhDbContext> options) : DbContext(options)
{
    public DbSet<Employee> Employees => Set<Employee>();

    public DbSet<AuditOutboxMessage> AuditOutbox => Set<AuditOutboxMessage>();

    protected override void OnModelCreating(ModelBuilder modelBuilder) =>
        modelBuilder.ApplyConfigurationsFromAssembly(typeof(RhDbContext).Assembly);
}

internal sealed class EmployeeConfiguration : IEntityTypeConfiguration<Employee>
{
    public void Configure(EntityTypeBuilder<Employee> builder)
    {
        builder.ToTable("Funcionarios");
        builder.HasKey(e => e.Id);
        builder.Property(e => e.Id).ValueGeneratedNever();
        builder.Property(e => e.Name).HasColumnName("Nome").HasMaxLength(Employee.NameMaxLength).IsRequired();
        builder.Property(e => e.Address).HasColumnName("Endereco").HasMaxLength(Employee.AddressMaxLength);
        builder.Property(e => e.Extension).HasColumnName("Ramal").HasMaxLength(Employee.ExtensionMaxLength).IsUnicode(false);
        builder.Property(e => e.Email).HasColumnName("EmailProfissional")
            .HasConversion(v => v.Value, v => EmailAddress.Create(v))
            .HasMaxLength(EmailAddress.MaxLength).IsRequired();
        builder.Property(e => e.Department).HasColumnName("Departamento")
            .HasConversion(v => v.Value, v => Department.Create(v))
            .HasMaxLength(Department.MaxLength).IsRequired();
        builder.Property(e => e.Salary).HasColumnName("Salario").HasPrecision(12, 2);
        builder.Property(e => e.AdmissionDate).HasColumnName("DataAdmissao");
        builder.Property(e => e.CreatedAt).HasColumnName("CriadoEm");
        builder.Property(e => e.UpdatedAt).HasColumnName("AtualizadoEm");
        builder.Property(e => e.RowVersion).IsRowVersion();

        builder.HasIndex(e => e.Email).IsUnique();
        builder.HasIndex(e => new { e.Department, e.Name });
    }
}

internal sealed class AuditOutboxMessageConfiguration : IEntityTypeConfiguration<AuditOutboxMessage>
{
    public void Configure(EntityTypeBuilder<AuditOutboxMessage> builder)
    {
        builder.ToTable("AuditoriaOutbox");
        builder.HasKey(m => m.Id);
        builder.Property(m => m.Id).ValueGeneratedNever();
        builder.Property(m => m.Action).HasConversion<string>().HasMaxLength(20);
        builder.Property(m => m.Snapshot).IsRequired();
        builder.Property(m => m.Changes).IsRequired();
        builder.Property(m => m.LastError).HasMaxLength(2000);
        builder.HasIndex(m => new { m.ProcessedAt, m.PoisonedAt, m.NextAttemptAt });
    }
}

internal sealed class EmployeeRepository(RhDbContext db) : IEmployeeRepository, IAuditOutbox, IUnitOfWork
{
    public void Add(Employee employee) => db.Employees.Add(employee);

    public void Remove(Employee employee) => db.Employees.Remove(employee);

    public Task<Employee?> FindAsync(Guid id, CancellationToken cancellationToken) =>
        db.Employees.FirstOrDefaultAsync(e => e.Id == id, cancellationToken);

    public async Task<PagedResult<Employee>> ListAsync(Department? department, int page, int pageSize, CancellationToken cancellationToken)
    {
        var query = db.Employees.AsNoTracking();
        if (department is not null)
            query = query.Where(e => e.Department == department);

        var total = await query.CountAsync(cancellationToken);
        var items = await query.OrderBy(e => e.Name).ThenBy(e => e.Id)
            .Skip((page - 1) * pageSize).Take(pageSize)
            .ToListAsync(cancellationToken);
        return new PagedResult<Employee>(items, page, pageSize, total);
    }

    public void SetExpectedVersion(Employee employee, byte[] version) =>
        db.Entry(employee).Property(e => e.RowVersion).OriginalValue = version;

    public void Enqueue(AuditOutboxMessage message) => db.AuditOutbox.Add(message);

    public async Task SaveChangesAsync(CancellationToken cancellationToken)
    {
        try
        {
            await db.SaveChangesAsync(cancellationToken);
        }
        catch (DbUpdateConcurrencyException)
        {
            throw new ConcurrencyConflictException("O funcionário foi alterado por outra requisição. Recarregue e tente novamente.");
        }
        catch (DbUpdateException ex) when (ex.InnerException is SqlException { Number: 2601 or 2627 })
        {
            throw new DuplicateEmailException();
        }
    }
}

internal sealed class EfOutboxStore(RhDbContext db) : IOutboxStore
{
    public async Task<IReadOnlyList<AuditOutboxMessage>> GetDueAsync(DateTimeOffset now, int batchSize, CancellationToken cancellationToken) =>
        await db.AuditOutbox
            .Where(m => m.ProcessedAt == null && m.PoisonedAt == null && m.NextAttemptAt <= now)
            .OrderBy(m => m.OccurredAt)
            .Take(batchSize)
            .ToListAsync(cancellationToken);

    public Task SaveAsync(CancellationToken cancellationToken) => db.SaveChangesAsync(cancellationToken);
}

/// <summary>Fábrica usada apenas pelo dotnet-ef em tempo de design.</summary>
internal sealed class RhDbContextFactory : IDesignTimeDbContextFactory<RhDbContext>
{
    public RhDbContext CreateDbContext(string[] args) =>
        new(new DbContextOptionsBuilder<RhDbContext>()
            .UseSqlServer("Server=localhost,14337;Database=RhCadastro;User Id=sa;Password=Dev_Only_Passw0rd!;TrustServerCertificate=True")
            .Options);
}
