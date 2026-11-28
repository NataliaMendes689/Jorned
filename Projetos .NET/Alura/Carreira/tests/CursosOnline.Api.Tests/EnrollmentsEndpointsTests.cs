using System.Net;

namespace CursosOnline.Api.Tests;

public class EnrollmentsEndpointsTests : IClassFixture<ApiFactory>
{
    private readonly ApiFactory _factory;

    public EnrollmentsEndpointsTests(ApiFactory factory)
    {
        _factory = factory;
    }

    private ApiClient NewClient() => new(_factory.CreateClient());

    private async Task<int> CriarCursoAsync(ApiClient admin)
    {
        var response = await admin.PostAsync("/api/courses", new
        {
            title = $"Curso {Guid.NewGuid():N}",
            description = "Descricao do curso de teste",
            category = "Backend",
            workloadHours = 40
        });

        response.EnsureSuccessStatusCode();
        var body = await admin.ReadAsync(response);
        return body.GetProperty("id").GetInt32();
    }

    private async Task<(ApiClient Client, int StudentId)> NovoEstudanteAsync(ApiClient admin)
    {
        var email = $"estudante-{Guid.NewGuid():N}@teste.com";
        var senha = "Senha@123456";

        var client = NewClient();
        var userId = await client.RegisterAsync(email, senha);

        var response = await admin.PostAsync("/api/students", new
        {
            userId,
            fullName = "Estudante de Teste",
            email
        });

        response.EnsureSuccessStatusCode();
        var body = await admin.ReadAsync(response);

        client.Authenticate(await client.LoginAsync(email, senha));

        return (client, body.GetProperty("id").GetInt32());
    }

    private async Task<ApiClient> AdminAsync()
    {
        var admin = NewClient();
        admin.Authenticate(await admin.LoginAsync(ApiFactory.AdminEmail, ApiFactory.AdminPassword));
        return admin;
    }

    [Fact]
    public async Task Estudante_se_matricula_e_a_segunda_tentativa_devolve_409()
    {
        var admin = await AdminAsync();
        var cursoId = await CriarCursoAsync(admin);
        var (estudante, _) = await NovoEstudanteAsync(admin);

        var primeira = await estudante.PostAsync("/api/enrollments", new { courseId = cursoId });
        var segunda = await estudante.PostAsync("/api/enrollments", new { courseId = cursoId });

        Assert.Equal(HttpStatusCode.Created, primeira.StatusCode);
        Assert.Equal(HttpStatusCode.Conflict, segunda.StatusCode);
    }

    [Fact]
    public async Task Estudante_nao_matricula_outra_pessoa()
    {
        var admin = await AdminAsync();
        var cursoId = await CriarCursoAsync(admin);
        var (estudante, _) = await NovoEstudanteAsync(admin);
        var (_, outroId) = await NovoEstudanteAsync(admin);

        var response = await estudante.PostAsync("/api/enrollments", new { courseId = cursoId, studentId = outroId });

        Assert.Equal(HttpStatusCode.Forbidden, response.StatusCode);
    }

    [Fact]
    public async Task Admin_precisa_informar_o_studentId()
    {
        var admin = await AdminAsync();
        var cursoId = await CriarCursoAsync(admin);

        var response = await admin.PostAsync("/api/enrollments", new { courseId = cursoId });

        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
    }

    [Fact]
    public async Task Estudante_desativado_nao_se_matricula()
    {
        var admin = await AdminAsync();
        var cursoId = await CriarCursoAsync(admin);
        var (estudante, estudanteId) = await NovoEstudanteAsync(admin);

        await admin.DeleteAsync($"/api/students/{estudanteId}");
        var response = await estudante.PostAsync("/api/enrollments", new { courseId = cursoId });

        Assert.Equal(HttpStatusCode.UnprocessableEntity, response.StatusCode);
    }

    [Fact]
    public async Task Rematricula_reativa_a_linha_existente()
    {
        var admin = await AdminAsync();
        var cursoId = await CriarCursoAsync(admin);
        var (estudante, estudanteId) = await NovoEstudanteAsync(admin);

        var criada = await estudante.PostAsync("/api/enrollments", new { courseId = cursoId });
        var matriculaId = (await estudante.ReadAsync(criada)).GetProperty("id").GetInt32();

        await estudante.DeleteAsync($"/api/enrollments/{matriculaId}");
        var rematricula = await estudante.PostAsync("/api/enrollments", new { courseId = cursoId });
        var body = await estudante.ReadAsync(rematricula);

        var lista = await estudante.GetAsync($"/api/students/{estudanteId}/enrollments");
        var total = (await estudante.ReadAsync(lista)).GetProperty("totalItems").GetInt32();

        Assert.Equal(HttpStatusCode.OK, rematricula.StatusCode);
        Assert.Equal(matriculaId, body.GetProperty("id").GetInt32());
        Assert.Equal(1, total);
    }

    [Fact]
    public async Task Estudante_nao_le_matriculas_de_outra_pessoa()
    {
        var admin = await AdminAsync();
        var (estudante, _) = await NovoEstudanteAsync(admin);
        var (_, outroId) = await NovoEstudanteAsync(admin);

        var response = await estudante.GetAsync($"/api/students/{outroId}/enrollments");

        Assert.Equal(HttpStatusCode.Forbidden, response.StatusCode);
    }

    [Fact]
    public async Task Curso_com_matricula_nao_pode_ser_removido()
    {
        var admin = await AdminAsync();
        var cursoId = await CriarCursoAsync(admin);
        var (estudante, _) = await NovoEstudanteAsync(admin);
        await estudante.PostAsync("/api/enrollments", new { courseId = cursoId });

        var response = await admin.DeleteAsync($"/api/courses/{cursoId}");

        Assert.Equal(HttpStatusCode.Conflict, response.StatusCode);
    }

    [Fact]
    public async Task Estudante_nao_lista_todos_os_estudantes()
    {
        var admin = await AdminAsync();
        var (estudante, _) = await NovoEstudanteAsync(admin);

        var response = await estudante.GetAsync("/api/students");

        Assert.Equal(HttpStatusCode.Forbidden, response.StatusCode);
    }

    [Fact]
    public async Task Email_repetido_entre_estudantes_devolve_409()
    {
        var admin = await AdminAsync();
        var email = $"estudante-{Guid.NewGuid():N}@teste.com";

        var primeiroUserId = await NewClient().RegisterAsync(email, "Senha@123456");
        var segundoUserId = await NewClient().RegisterAsync($"outro-{Guid.NewGuid():N}@teste.com", "Senha@123456");

        var primeira = await admin.PostAsync("/api/students", new { userId = primeiroUserId, fullName = "Primeiro Nome", email });
        var segunda = await admin.PostAsync("/api/students", new { userId = segundoUserId, fullName = "Segundo Nome", email });

        Assert.Equal(HttpStatusCode.Created, primeira.StatusCode);
        Assert.Equal(HttpStatusCode.Conflict, segunda.StatusCode);
    }
}
