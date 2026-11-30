using Microsoft.AspNetCore.Diagnostics;
using Microsoft.AspNetCore.Mvc;
using RhCadastro.Application;

namespace RhCadastro.Api;

/// <summary>Converte exceções conhecidas em respostas RFC 9457 (application/problem+json).</summary>
internal sealed class ProblemDetailsExceptionHandler(IProblemDetailsService problemDetailsService) : IExceptionHandler
{
    private const string Rfc9110 = "https://tools.ietf.org/html/rfc9110#section-";

    public async ValueTask<bool> TryHandleAsync(HttpContext httpContext, Exception exception, CancellationToken cancellationToken)
    {
        var problem = Map(exception);
        if (problem is null)
            return false;

        httpContext.Response.StatusCode = problem.Status!.Value;
        return await problemDetailsService.TryWriteAsync(new ProblemDetailsContext
        {
            HttpContext = httpContext,
            ProblemDetails = problem,
            Exception = exception
        });
    }

    internal static ProblemDetails? Map(Exception exception) => exception switch
    {
        RequestValidationException validation => new HttpValidationProblemDetails(validation.Errors.ToDictionary(e => e.Key, e => e.Value))
        {
            Status = StatusCodes.Status400BadRequest,
            Title = "Um ou mais campos são inválidos.",
            Type = Rfc9110 + "15.5.1"
        },
        EmployeeNotFoundException notFound => Problem(StatusCodes.Status404NotFound, "Funcionário não encontrado.", notFound.Message, "15.5.5"),
        ConcurrencyConflictException conflict => Problem(StatusCodes.Status409Conflict, "Conflito de concorrência.", conflict.Message, "15.5.10"),
        DuplicateEmailException duplicate => Problem(StatusCodes.Status409Conflict, "E-mail já cadastrado.", duplicate.Message, "15.5.10"),
        BadHttpRequestException badRequest => Problem(badRequest.StatusCode, "Requisição inválida.", badRequest.Message, "15.5.1"),
        _ => null
    };

    private static ProblemDetails Problem(int status, string title, string detail, string section) =>
        new() { Status = status, Title = title, Detail = detail, Type = Rfc9110 + section };
}
