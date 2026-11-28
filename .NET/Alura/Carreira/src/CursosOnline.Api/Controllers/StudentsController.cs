using CursosOnline.Api.Data;
using CursosOnline.Api.Dtos;
using CursosOnline.Api.Dtos.Students;
using CursosOnline.Api.Models;
using CursosOnline.Api.Security;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Identity;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Swashbuckle.AspNetCore.Annotations;

namespace CursosOnline.Api.Controllers;

[ApiController]
[Route("api/students")]
[Authorize]
public class StudentsController : ControllerBase
{
    private readonly AppDbContext _context;
    private readonly UserManager<ApplicationUser> _userManager;

    public StudentsController(AppDbContext context, UserManager<ApplicationUser> userManager)
    {
        _context = context;
        _userManager = userManager;
    }

    [HttpGet]
    [Authorize(Roles = Roles.Admin)]
    [SwaggerOperation(Summary = "Lista estudantes", Description = "Exige o papel Admin, porque expoe e-mail de outras pessoas. Filtra por search (nome ou e-mail) e por isActive.")]
    [ProducesResponseType(typeof(PagedResult<StudentResponse>), StatusCodes.Status200OK)]
    [ProducesResponseType(StatusCodes.Status403Forbidden)]
    public async Task<ActionResult<PagedResult<StudentResponse>>> List([FromQuery] StudentQuery query)
    {
        var students = _context.Students.AsNoTracking();

        if (!string.IsNullOrWhiteSpace(query.Search))
        {
            students = students.Where(student =>
                student.FullName.Contains(query.Search) || student.Email.Contains(query.Search));
        }

        if (query.IsActive is not null)
        {
            students = students.Where(student => student.IsActive == query.IsActive);
        }

        var totalItems = await students.CountAsync();

        var items = await students
            .OrderBy(student => student.FullName)
            .Skip(query.Skip)
            .Take(query.PageSize)
            .ToListAsync();

        return Ok(new PagedResult<StudentResponse>
        {
            Items = items.Select(StudentResponse.From).ToList(),
            Page = query.Page,
            PageSize = query.PageSize,
            TotalItems = totalItems
        });
    }

    [HttpGet("me")]
    [SwaggerOperation(Summary = "Devolve o perfil do usuario autenticado", Description = "Qualquer usuario autenticado. Resolve o estudante pelo sub do token.")]
    [ProducesResponseType(typeof(StudentResponse), StatusCodes.Status200OK)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status404NotFound)]
    public async Task<ActionResult<StudentResponse>> Me()
    {
        var userId = User.GetUserId();
        var student = await _context.Students.AsNoTracking().FirstOrDefaultAsync(s => s.UserId == userId);

        if (student is null)
        {
            return Problem(
                statusCode: StatusCodes.Status404NotFound,
                title: "Perfil nao encontrado",
                detail: "O usuario autenticado ainda nao tem perfil de estudante.");
        }

        return Ok(StudentResponse.From(student));
    }

    [HttpGet("{id:int}")]
    [SwaggerOperation(Summary = "Detalha um estudante", Description = "Admin ou o proprio estudante.")]
    [ProducesResponseType(typeof(StudentResponse), StatusCodes.Status200OK)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status403Forbidden)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status404NotFound)]
    public async Task<ActionResult<StudentResponse>> GetById(int id)
    {
        var student = await _context.Students.AsNoTracking().FirstOrDefaultAsync(s => s.Id == id);

        if (student is null)
        {
            return StudentNotFound(id);
        }

        if (!CanAccess(student))
        {
            return Forbidden();
        }

        return Ok(StudentResponse.From(student));
    }

    [HttpPost]
    [Authorize(Roles = Roles.Admin)]
    [SwaggerOperation(Summary = "Cria o perfil de estudante", Description = "Exige o papel Admin. O userId e o id devolvido por POST /api/auth/register.")]
    [ProducesResponseType(typeof(StudentResponse), StatusCodes.Status201Created)]
    [ProducesResponseType(typeof(ValidationProblemDetails), StatusCodes.Status400BadRequest)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status404NotFound)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status409Conflict)]
    public async Task<ActionResult<StudentResponse>> Create(StudentCreateRequest request)
    {
        var user = await _userManager.FindByIdAsync(request.UserId);

        if (user is null)
        {
            return Problem(
                statusCode: StatusCodes.Status404NotFound,
                title: "Usuario nao encontrado",
                detail: $"Nao existe usuario do Identity com o id {request.UserId}.");
        }

        if (await _context.Students.AnyAsync(s => s.UserId == request.UserId))
        {
            return Problem(
                statusCode: StatusCodes.Status409Conflict,
                title: "Usuario ja tem perfil",
                detail: "Esse usuario ja esta vinculado a um estudante.");
        }

        var email = request.Email.Trim();

        if (await _context.Students.AnyAsync(s => s.Email == email))
        {
            return EmailInUse();
        }

        var student = new Student
        {
            UserId = request.UserId,
            FullName = request.FullName.Trim(),
            Email = email,
            RegisteredAt = DateTime.UtcNow,
            IsActive = true
        };

        _context.Students.Add(student);
        await _context.SaveChangesAsync();

        return CreatedAtAction(nameof(GetById), new { id = student.Id }, StudentResponse.From(student));
    }

    [HttpPut("{id:int}")]
    [SwaggerOperation(Summary = "Atualiza o perfil", Description = "Admin ou o proprio estudante.")]
    [ProducesResponseType(StatusCodes.Status204NoContent)]
    [ProducesResponseType(typeof(ValidationProblemDetails), StatusCodes.Status400BadRequest)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status403Forbidden)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status409Conflict)]
    public async Task<IActionResult> Update(int id, StudentUpdateRequest request)
    {
        var student = await _context.Students.FirstOrDefaultAsync(s => s.Id == id);

        if (student is null)
        {
            return StudentNotFound(id);
        }

        if (!CanAccess(student))
        {
            return Forbidden();
        }

        var email = request.Email.Trim();

        if (await _context.Students.AnyAsync(s => s.Email == email && s.Id != id))
        {
            return EmailInUse();
        }

        student.FullName = request.FullName.Trim();
        student.Email = email;

        await _context.SaveChangesAsync();

        return NoContent();
    }

    [HttpDelete("{id:int}")]
    [Authorize(Roles = Roles.Admin)]
    [SwaggerOperation(Summary = "Desativa um estudante", Description = "Exige o papel Admin. E soft delete: marca IsActive como false e mantem o historico de matriculas.")]
    [ProducesResponseType(StatusCodes.Status204NoContent)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status404NotFound)]
    public async Task<IActionResult> Deactivate(int id)
    {
        var student = await _context.Students.FirstOrDefaultAsync(s => s.Id == id);

        if (student is null)
        {
            return StudentNotFound(id);
        }

        student.IsActive = false;
        await _context.SaveChangesAsync();

        return NoContent();
    }

    private bool CanAccess(Student student)
    {
        return User.IsAdmin() || student.UserId == User.GetUserId();
    }

    private ObjectResult StudentNotFound(int id)
    {
        return Problem(
            statusCode: StatusCodes.Status404NotFound,
            title: "Estudante nao encontrado",
            detail: $"Nao existe estudante com o id {id}.");
    }

    private ObjectResult Forbidden()
    {
        return Problem(
            statusCode: StatusCodes.Status403Forbidden,
            title: "Acesso negado",
            detail: "Voce so pode acessar o seu proprio perfil.");
    }

    private ObjectResult EmailInUse()
    {
        return Problem(
            statusCode: StatusCodes.Status409Conflict,
            title: "E-mail ja usado",
            detail: "Ja existe outro estudante com esse e-mail.");
    }
}
