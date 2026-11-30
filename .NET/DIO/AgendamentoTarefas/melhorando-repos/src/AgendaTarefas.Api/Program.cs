using System.Text.Json.Serialization;
using AgendaTarefas.Api;
using AgendaTarefas.Application;
using AgendaTarefas.Infrastructure;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection.Extensions;
using Microsoft.OpenApi;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddProblemDetails();
builder.Services.AddExceptionHandler<ProblemDetailsExceptionHandler>();
builder.Services.Configure<RouteHandlerOptions>(o => o.ThrowOnBadRequest = true);
builder.Services.ConfigureHttpJsonOptions(o => o.SerializerOptions.Converters.Add(new JsonStringEnumConverter()));
builder.Services.TryAddSingleton(TimeProvider.System);

builder.Services.AddApplication();
builder.Services.AddInfrastructure();
builder.Services.AddHealthChecks().AddDbContextCheck<TasksDbContext>("sqlserver");

builder.Services.AddOpenApi(options => options.AddDocumentTransformer((document, _, _) =>
{
    document.Info = new OpenApiInfo
    {
        Title = "Agenda de Tarefas API",
        Version = "v1",
        Description = "Gerenciador de tarefas com filtros por título, dia local e situação, paginação, ETag/If-Match e erros RFC 9457."
    };
    return Task.CompletedTask;
}));

var app = builder.Build();

app.UseExceptionHandler();
app.UseStatusCodePages();

if (app.Configuration.GetValue<bool>("Database:MigrateOnStartup"))
{
    await using var scope = app.Services.CreateAsyncScope();
    await scope.ServiceProvider.GetRequiredService<TasksDbContext>().Database.MigrateAsync();
}

app.MapOpenApi();
if (app.Environment.IsDevelopment())
    app.UseSwaggerUI(o => o.SwaggerEndpoint("/openapi/v1.json", "Agenda de Tarefas v1"));

app.MapHealthChecks("/health");
app.MapTaskEndpoints();

await app.RunAsync();

/// <summary>Ponto de entrada exposto para WebApplicationFactory.</summary>
public partial class Program;
