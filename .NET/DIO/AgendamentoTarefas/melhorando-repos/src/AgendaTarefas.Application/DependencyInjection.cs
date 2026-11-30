using FluentValidation;
using Microsoft.Extensions.DependencyInjection;

namespace AgendaTarefas.Application;

/// <summary>Registro dos serviços da camada de aplicação.</summary>
public static class DependencyInjection
{
    public static IServiceCollection AddApplication(this IServiceCollection services)
    {
        services.AddSingleton<IValidator<CreateTaskRequest>, TaskDetailsValidator<CreateTaskRequest>>();
        services.AddSingleton<IValidator<UpdateTaskRequest>, TaskDetailsValidator<UpdateTaskRequest>>();
        services.AddSingleton<IValidator<SearchTasksRequest>, SearchTasksValidator>();
        services.AddScoped<TaskService>();
        return services;
    }
}
