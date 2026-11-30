using AgendaTarefas.Application;
using Microsoft.AspNetCore.Http.HttpResults;

namespace AgendaTarefas.Api;

/// <summary>Endpoints REST versionados de tarefas.</summary>
public static class TaskEndpoints
{
    public const string BasePath = "/api/v1/tarefas";

    public static IEndpointRouteBuilder MapTaskEndpoints(this IEndpointRouteBuilder app)
    {
        var group = app.MapGroup(BasePath).WithTags("Tarefas");

        group.MapGet("/", async ([AsParameters] SearchTasksRequest query, TaskService service, CancellationToken ct) =>
                TypedResults.Ok(await service.SearchAsync(query, ct)))
            .WithName("ListarTarefas")
            .WithSummary("Lista tarefas com filtros, ordenação e paginação.")
            .WithDescription("Filtros: title (contém, sem diferenciar maiúsculas e acentos), date (yyyy-MM-dd, dia local do servidor convertido para UTC), status (Pending|Done). Ordenação: sortBy (dueAt|title|createdAt) e sortDirection (asc|desc). Paginação: page (>= 1) e pageSize (1 a 100).")
            .ProducesValidationProblem();

        group.MapGet("/{id:guid}", async (Guid id, TaskService service, HttpContext http, CancellationToken ct) =>
                WithETag(http, await service.GetAsync(id, ct)))
            .WithName("ObterTarefa")
            .WithSummary("Obtém uma tarefa pelo identificador.")
            .WithDescription("Retorna o cabeçalho ETag com a versão atual, usada em If-Match nas alterações.")
            .ProducesProblem(StatusCodes.Status404NotFound);

        group.MapPost("/", async (CreateTaskRequest request, TaskService service, HttpContext http, CancellationToken ct) =>
            {
                var created = await service.CreateAsync(request, ct);
                SetETag(http, created);
                return TypedResults.Created($"{BasePath}/{created.Id}", created);
            })
            .WithName("CriarTarefa")
            .WithSummary("Cria uma tarefa pendente.")
            .WithDescription("Exemplo: {\"title\":\"Revisar relatório\",\"description\":\"Conferir totais\",\"dueAt\":\"2026-12-01T09:00:00-03:00\"}")
            .ProducesValidationProblem();

        group.MapPut("/{id:guid}", async (Guid id, UpdateTaskRequest request, TaskService service, HttpContext http, CancellationToken ct) =>
                WithETag(http, await service.UpdateAsync(id, request, IfMatch(http), ct)))
            .WithName("AlterarTarefa")
            .WithSummary("Altera título, descrição e data de uma tarefa.")
            .WithDescription("Envie If-Match com o ETag lido para evitar sobrescrever alterações de outra pessoa (412 se a versão mudou).")
            .ProducesValidationProblem()
            .ProducesProblem(StatusCodes.Status404NotFound)
            .ProducesProblem(StatusCodes.Status409Conflict)
            .ProducesProblem(StatusCodes.Status412PreconditionFailed);

        group.MapPost("/{id:guid}/concluir", async (Guid id, TaskService service, HttpContext http, CancellationToken ct) =>
                WithETag(http, await service.CompleteAsync(id, IfMatch(http), ct)))
            .WithName("ConcluirTarefa")
            .WithSummary("Conclui uma tarefa pendente e registra completedAt.")
            .ProducesProblem(StatusCodes.Status404NotFound)
            .ProducesProblem(StatusCodes.Status409Conflict)
            .ProducesProblem(StatusCodes.Status412PreconditionFailed);

        group.MapPost("/{id:guid}/reabrir", async (Guid id, TaskService service, HttpContext http, CancellationToken ct) =>
                WithETag(http, await service.ReopenAsync(id, IfMatch(http), ct)))
            .WithName("ReabrirTarefa")
            .WithSummary("Reabre uma tarefa concluída.")
            .ProducesProblem(StatusCodes.Status404NotFound)
            .ProducesProblem(StatusCodes.Status409Conflict)
            .ProducesProblem(StatusCodes.Status412PreconditionFailed);

        group.MapDelete("/{id:guid}", async (Guid id, TaskService service, HttpContext http, CancellationToken ct) =>
            {
                await service.DeleteAsync(id, IfMatch(http), ct);
                return TypedResults.NoContent();
            })
            .WithName("ExcluirTarefa")
            .WithSummary("Exclui uma tarefa.")
            .ProducesProblem(StatusCodes.Status404NotFound)
            .ProducesProblem(StatusCodes.Status412PreconditionFailed);

        return app;
    }

    private static Ok<TaskItemDto> WithETag(HttpContext http, TaskItemDto dto)
    {
        SetETag(http, dto);
        return TypedResults.Ok(dto);
    }

    private static void SetETag(HttpContext http, TaskItemDto dto) =>
        http.Response.Headers.ETag = $"\"{dto.Version}\"";

    /// <summary>Extrai a versão do cabeçalho If-Match, aceitando aspas e o prefixo W/.</summary>
    internal static string? IfMatch(HttpContext http)
    {
        var raw = http.Request.Headers.IfMatch.ToString().Trim();
        if (raw.Length == 0)
            return null;
        if (raw.StartsWith("W/", StringComparison.Ordinal))
            raw = raw[2..];
        return raw.Trim('"');
    }
}
