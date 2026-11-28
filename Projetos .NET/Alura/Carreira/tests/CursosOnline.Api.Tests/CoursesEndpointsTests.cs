using System.Net;

namespace CursosOnline.Api.Tests;

public class CoursesEndpointsTests : IClassFixture<ApiFactory>
{
    private readonly ApiFactory _factory;

    public CoursesEndpointsTests(ApiFactory factory)
    {
        _factory = factory;
    }

    private ApiClient NewClient() => new(_factory.CreateClient());

    private static object NovoCurso(string titulo) => new
    {
        title = titulo,
        description = "Descricao do curso de teste",
        category = "Backend",
        workloadHours = 40
    };

    [Fact]
    public async Task Listagem_de_cursos_e_publica()
    {
        var client = NewClient();

        var response = await client.GetAsync("/api/courses");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
    }

    [Fact]
    public async Task Criar_curso_sem_token_devolve_401()
    {
        var client = NewClient();

        var response = await client.PostAsync("/api/courses", NovoCurso("Curso sem token"));

        Assert.Equal(HttpStatusCode.Unauthorized, response.StatusCode);
    }

    [Fact]
    public async Task Admin_cria_curso()
    {
        var client = NewClient();
        client.Authenticate(await client.LoginAsync(ApiFactory.AdminEmail, ApiFactory.AdminPassword));

        var response = await client.PostAsync("/api/courses", NovoCurso($"Curso {Guid.NewGuid():N}"));
        var body = await client.ReadAsync(response);

        Assert.Equal(HttpStatusCode.Created, response.StatusCode);
        Assert.True(body.GetProperty("id").GetInt32() > 0);
    }

    [Fact]
    public async Task Estudante_nao_cria_curso()
    {
        var client = NewClient();
        var email = $"estudante-{Guid.NewGuid():N}@teste.com";
        await client.RegisterAsync(email, "Senha@123456");
        client.Authenticate(await client.LoginAsync(email, "Senha@123456"));

        var response = await client.PostAsync("/api/courses", NovoCurso("Curso proibido"));

        Assert.Equal(HttpStatusCode.Forbidden, response.StatusCode);
    }

    [Fact]
    public async Task Titulo_com_menos_de_tres_caracteres_depois_do_trim_devolve_400()
    {
        var client = NewClient();
        client.Authenticate(await client.LoginAsync(ApiFactory.AdminEmail, ApiFactory.AdminPassword));

        var response = await client.PostAsync("/api/courses", NovoCurso("  ab  "));
        var body = await client.ReadAsync(response);

        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
        Assert.True(body.GetProperty("errors").TryGetProperty("Title", out _));
    }

    [Fact]
    public async Task Pagina_muito_alta_nao_devolve_a_primeira_pagina()
    {
        var client = NewClient();
        client.Authenticate(await client.LoginAsync(ApiFactory.AdminEmail, ApiFactory.AdminPassword));
        await client.PostAsync("/api/courses", NovoCurso($"Curso {Guid.NewGuid():N}"));

        var response = await client.GetAsync($"/api/courses?page={int.MaxValue}");
        var body = await client.ReadAsync(response);

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        Assert.Empty(body.GetProperty("items").EnumerateArray());
    }

    [Fact]
    public async Task PageSize_acima_do_limite_cai_para_cinquenta()
    {
        var client = NewClient();

        var response = await client.GetAsync("/api/courses?pageSize=999");
        var body = await client.ReadAsync(response);

        Assert.Equal(50, body.GetProperty("pageSize").GetInt32());
    }

    [Fact]
    public async Task Rota_inexistente_devolve_problem_details()
    {
        var client = NewClient();

        var response = await client.GetAsync("/api/nao-existe");
        var body = await client.ReadAsync(response);

        Assert.Equal(HttpStatusCode.NotFound, response.StatusCode);
        Assert.Equal(404, body.GetProperty("status").GetInt32());
    }
}
