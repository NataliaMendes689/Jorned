using AgendaTarefas.Application;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Design;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;

namespace AgendaTarefas.Infrastructure;

/// <summary>Registro do EF Core e do repositório.</summary>
public static class DependencyInjection
{
    public const string ConnectionStringName = "Tarefas";

    /// <summary>A connection string é lida na resolução do contexto, permitindo sobrescrita em testes.</summary>
    public static IServiceCollection AddInfrastructure(this IServiceCollection services)
    {
        services.AddDbContext<TasksDbContext>((sp, options) =>
        {
            var connectionString = sp.GetRequiredService<IConfiguration>().GetConnectionString(ConnectionStringName)
                ?? throw new InvalidOperationException($"Connection string '{ConnectionStringName}' não configurada.");
            options.UseSqlServer(connectionString, sql => sql.EnableRetryOnFailure());
        });
        services.AddScoped<ITaskRepository, TaskRepository>();
        return services;
    }
}

/// <summary>Fábrica usada apenas pelo dotnet-ef para gerar migrações.</summary>
internal sealed class DesignTimeTasksDbContextFactory : IDesignTimeDbContextFactory<TasksDbContext>
{
    public TasksDbContext CreateDbContext(string[] args) =>
        new(new DbContextOptionsBuilder<TasksDbContext>()
            .UseSqlServer("Server=localhost,14335;Database=AgendaTarefas;User Id=sa;Password=Dev_Only_Passw0rd!;TrustServerCertificate=True")
            .Options);
}
