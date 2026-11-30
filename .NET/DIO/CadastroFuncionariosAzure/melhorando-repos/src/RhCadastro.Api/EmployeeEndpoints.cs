using Microsoft.AspNetCore.Http.HttpResults;
using RhCadastro.Application;

namespace RhCadastro.Api;

public static class EmployeeEndpoints
{
    public static IEndpointRouteBuilder MapEmployeeEndpoints(this IEndpointRouteBuilder app)
    {
        var group = app.MapGroup("/api/v1/funcionarios").WithTags("Funcionários");

        group.MapGet("/", async (EmployeeService service, string? departamento, int? page, int? pageSize, CancellationToken ct) =>
                TypedResults.Ok(await service.ListAsync(departamento, page ?? 1, pageSize ?? 20, ct)))
            .WithName("ListarFuncionarios")
            .WithSummary("Lista funcionários")
            .WithDescription("Lista paginada ordenada por nome; filtra opcionalmente pelo departamento (sem diferenciar maiúsculas).")
            .ProducesValidationProblem();

        group.MapGet("/{id:guid}", async (Guid id, EmployeeService service, HttpContext http, CancellationToken ct) =>
            {
                var employee = await service.GetAsync(id, ct);
                SetETag(http, employee);
                return TypedResults.Ok(employee);
            })
            .WithName("ObterFuncionario")
            .WithSummary("Obtém um funcionário")
            .WithDescription("Devolve o funcionário e o cabeçalho ETag com a versão (rowversion).")
            .ProducesProblem(StatusCodes.Status404NotFound);

        group.MapPost("/", async (EmployeeRequest request, EmployeeService service, HttpContext http, CancellationToken ct) =>
            {
                var employee = await service.CreateAsync(request, ct);
                SetETag(http, employee);
                return TypedResults.CreatedAtRoute(employee, "ObterFuncionario", new { id = employee.Id });
            })
            .WithName("CriarFuncionario")
            .WithSummary("Cadastra um funcionário")
            .WithDescription("Grava o funcionário e, na mesma transação, a entrada de auditoria 'Inclusao' na outbox.")
            .ProducesValidationProblem();

        group.MapPut("/{id:guid}", async (Guid id, EmployeeRequest request, EmployeeService service, HttpContext http, CancellationToken ct) =>
            {
                var employee = await service.UpdateAsync(id, request, ReadIfMatch(http), ct);
                SetETag(http, employee);
                return TypedResults.Ok(employee);
            })
            .WithName("AtualizarFuncionario")
            .WithSummary("Atualiza um funcionário")
            .WithDescription("Substitui os dados; gera auditoria 'Atualizacao' com os campos alterados. If-Match opcional (409 em conflito).")
            .ProducesValidationProblem()
            .ProducesProblem(StatusCodes.Status404NotFound)
            .ProducesProblem(StatusCodes.Status409Conflict);

        group.MapDelete("/{id:guid}", async Task<NoContent> (Guid id, EmployeeService service, HttpContext http, CancellationToken ct) =>
            {
                await service.DeleteAsync(id, ReadIfMatch(http), ct);
                return TypedResults.NoContent();
            })
            .WithName("RemoverFuncionario")
            .WithSummary("Remove um funcionário")
            .WithDescription("Remove o registro do SQL e gera a auditoria 'Remocao'. O histórico permanece consultável.")
            .ProducesProblem(StatusCodes.Status404NotFound)
            .ProducesProblem(StatusCodes.Status409Conflict);

        group.MapGet("/{id:guid}/historico", async (Guid id, EmployeeService service, CancellationToken ct) =>
                TypedResults.Ok(await service.HistoryAsync(id, ct)))
            .WithName("HistoricoFuncionario")
            .WithSummary("Histórico de alterações")
            .WithDescription("Lê o Azure Table Storage (PartitionKey = id) e devolve do mais recente para o mais antigo.")
            .ProducesProblem(StatusCodes.Status404NotFound);

        return app;
    }

    private static void SetETag(HttpContext http, EmployeeResponse employee) =>
        http.Response.Headers.ETag = $"\"{employee.Versao}\"";

    private static byte[]? ReadIfMatch(HttpContext http)
    {
        var raw = http.Request.Headers.IfMatch.ToString();
        if (string.IsNullOrWhiteSpace(raw) || raw.Trim() == "*")
            return null;

        var value = raw.Trim();
        if (value.StartsWith("W/", StringComparison.Ordinal))
            value = value[2..];
        value = value.Trim('"');

        try
        {
            return Convert.FromBase64String(value);
        }
        catch (FormatException)
        {
            throw new RequestValidationException(new Dictionary<string, string[]> { ["If-Match"] = ["ETag inválido."] });
        }
    }
}
