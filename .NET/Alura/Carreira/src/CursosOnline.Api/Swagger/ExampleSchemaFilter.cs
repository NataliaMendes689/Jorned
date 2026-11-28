using CursosOnline.Api.Dtos.Auth;
using CursosOnline.Api.Dtos.Courses;
using CursosOnline.Api.Dtos.Enrollments;
using CursosOnline.Api.Dtos.Students;
using Microsoft.OpenApi.Any;
using Microsoft.OpenApi.Models;
using Swashbuckle.AspNetCore.SwaggerGen;

namespace CursosOnline.Api.Swagger;

public class ExampleSchemaFilter : ISchemaFilter
{
    private static readonly Dictionary<Type, IOpenApiAny> Examples = new()
    {
        [typeof(RegisterRequest)] = Object(
            ("email", "ana@exemplo.com"),
            ("password", "Senha@123")),

        [typeof(LoginRequest)] = Object(
            ("email", "admin@cursosonline.local"),
            ("password", "Senha@123")),

        [typeof(RefreshRequest)] = Object(
            ("refreshToken", "urz9u24Hc6DLg3qWU0erzgHNFdDwRETKwUz5q2UfQkg=")),

        [typeof(CourseRequest)] = Object(
            ("title", "ASP.NET Core na pratica"),
            ("description", "Construcao de APIs REST com autenticacao."),
            ("category", "Backend"),
            ("workloadHours", 60)),

        [typeof(StudentCreateRequest)] = Object(
            ("userId", "e7c28fec-59b4-4755-b962-45c18706d34b"),
            ("fullName", "Ana Souza"),
            ("email", "ana@exemplo.com")),

        [typeof(StudentUpdateRequest)] = Object(
            ("fullName", "Ana Souza Lima"),
            ("email", "ana.lima@exemplo.com")),

        [typeof(EnrollmentRequest)] = Object(
            ("courseId", 1))
    };

    public void Apply(OpenApiSchema schema, SchemaFilterContext context)
    {
        if (Examples.TryGetValue(context.Type, out var example))
        {
            schema.Example = example;
        }
    }

    private static OpenApiObject Object(params (string Key, object Value)[] fields)
    {
        var result = new OpenApiObject();

        foreach (var (key, value) in fields)
        {
            result[key] = value switch
            {
                int number => new OpenApiInteger(number),
                bool flag => new OpenApiBoolean(flag),
                _ => new OpenApiString(value.ToString())
            };
        }

        return result;
    }
}
