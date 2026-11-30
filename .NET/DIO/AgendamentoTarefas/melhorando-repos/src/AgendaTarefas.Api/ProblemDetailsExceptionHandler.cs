using System.Text.Json;
using AgendaTarefas.Application;
using AgendaTarefas.Domain;
using FluentValidation;
using Microsoft.AspNetCore.Diagnostics;
using Microsoft.AspNetCore.Mvc;

namespace AgendaTarefas.Api;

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
        ValidationException validation => new HttpValidationProblemDetails(
            validation.Errors
                .GroupBy(e => JsonNamingPolicy.CamelCase.ConvertName(e.PropertyName))
                .ToDictionary(g => g.Key, g => g.Select(e => e.ErrorMessage).Distinct().ToArray()))
        {
            Status = StatusCodes.Status400BadRequest,
            Title = "Um ou mais campos são inválidos.",
            Type = Rfc9110 + "15.5.1"
        },
        TaskNotFoundException notFound => Problem(StatusCodes.Status404NotFound, "Tarefa não encontrada.", notFound.Message, "15.5.5"),
        PreconditionFailedException precondition => Problem(StatusCodes.Status412PreconditionFailed, "Versão desatualizada.", precondition.Message, "15.5.13"),
        ConcurrencyConflictException conflict => Problem(StatusCodes.Status409Conflict, "Conflito de concorrência.", conflict.Message, "15.5.10"),
        DomainException domain => WithCode(
            domain.Error.Kind == DomainErrorKind.Conflict
                ? Problem(StatusCodes.Status409Conflict, "Operação incompatível com a situação da tarefa.", domain.Message, "15.5.10")
                : Problem(StatusCodes.Status400BadRequest, "Regra de negócio violada.", domain.Message, "15.5.1"),
            domain.Error.Code),
        BadHttpRequestException badRequest => Problem(badRequest.StatusCode, "Requisição inválida.", badRequest.Message, "15.5.1"),
        _ => null
    };

    private static ProblemDetails Problem(int status, string title, string detail, string section) =>
        new() { Status = status, Title = title, Detail = detail, Type = Rfc9110 + section };

    private static ProblemDetails WithCode(ProblemDetails problem, string code)
    {
        problem.Extensions["code"] = code;
        return problem;
    }
}
