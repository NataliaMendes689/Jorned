using Microsoft.Extensions.DependencyInjection;

namespace RhCadastro.Application;

public static class DependencyInjection
{
    public static IServiceCollection AddApplication(this IServiceCollection services)
    {
        services.AddScoped<EmployeeService>();
        services.AddScoped<OutboxDispatcher>();
        return services;
    }
}
