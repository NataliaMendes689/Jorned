using CursosOnline.Api.Data;
using CursosOnline.Api.Dtos;
using CursosOnline.Api.Dtos.Courses;
using CursosOnline.Api.Models;
using CursosOnline.Api.Security;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Swashbuckle.AspNetCore.Annotations;

namespace CursosOnline.Api.Controllers;

[ApiController]
[Route("api/courses")]
public class CoursesController : ControllerBase
{
    private readonly AppDbContext _context;

    public CoursesController(AppDbContext context)
    {
        _context = context;
    }

    [HttpGet]
    [AllowAnonymous]
    [SwaggerOperation(Summary = "Lista cursos com paginacao e filtros", Description = "Anonimo permitido. page padrao 1, pageSize padrao 10 e limite 50. Filtra por category, busca por parte do title, ordena por title ou createdAt.")]
    [ProducesResponseType(typeof(PagedResult<CourseResponse>), StatusCodes.Status200OK)]
    public async Task<ActionResult<PagedResult<CourseResponse>>> List([FromQuery] CourseQuery query)
    {
        var courses = _context.Courses.AsNoTracking();

        if (!string.IsNullOrWhiteSpace(query.Category))
        {
            courses = courses.Where(course => course.Category == query.Category);
        }

        if (!string.IsNullOrWhiteSpace(query.Search))
        {
            courses = courses.Where(course => course.Title.Contains(query.Search));
        }

        courses = (query.SortBy?.ToLowerInvariant(), query.Desc) switch
        {
            ("title", true) => courses.OrderByDescending(course => course.Title),
            ("title", false) => courses.OrderBy(course => course.Title),
            (_, true) => courses.OrderByDescending(course => course.CreatedAt),
            _ => courses.OrderBy(course => course.CreatedAt)
        };

        var totalItems = await courses.CountAsync();

        var items = await courses
            .Skip(query.Skip)
            .Take(query.PageSize)
            .ToListAsync();

        return Ok(new PagedResult<CourseResponse>
        {
            Items = items.Select(CourseResponse.From).ToList(),
            Page = query.Page,
            PageSize = query.PageSize,
            TotalItems = totalItems
        });
    }

    [HttpGet("{id:int}")]
    [AllowAnonymous]
    [SwaggerOperation(Summary = "Detalha um curso", Description = "Anonimo permitido.")]
    [ProducesResponseType(typeof(CourseResponse), StatusCodes.Status200OK)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status404NotFound)]
    public async Task<ActionResult<CourseResponse>> GetById(int id)
    {
        var course = await _context.Courses.AsNoTracking().FirstOrDefaultAsync(c => c.Id == id);

        if (course is null)
        {
            return CourseNotFound(id);
        }

        return Ok(CourseResponse.From(course));
    }

    [HttpPost]
    [Authorize(Roles = $"{Roles.Admin},{Roles.Instructor}")]
    [SwaggerOperation(Summary = "Cria um curso", Description = "Exige o papel Admin ou Instructor.")]
    [ProducesResponseType(typeof(CourseResponse), StatusCodes.Status201Created)]
    [ProducesResponseType(typeof(ValidationProblemDetails), StatusCodes.Status400BadRequest)]
    [ProducesResponseType(StatusCodes.Status401Unauthorized)]
    [ProducesResponseType(StatusCodes.Status403Forbidden)]
    public async Task<ActionResult<CourseResponse>> Create(CourseRequest request)
    {
        var course = new Course
        {
            Title = request.Title.Trim(),
            Description = request.Description.Trim(),
            Category = request.Category.Trim(),
            WorkloadHours = request.WorkloadHours,
            CreatedAt = DateTime.UtcNow
        };

        _context.Courses.Add(course);
        await _context.SaveChangesAsync();

        return CreatedAtAction(nameof(GetById), new { id = course.Id }, CourseResponse.From(course));
    }

    [HttpPut("{id:int}")]
    [Authorize(Roles = $"{Roles.Admin},{Roles.Instructor}")]
    [SwaggerOperation(Summary = "Atualiza um curso", Description = "Exige o papel Admin ou Instructor.")]
    [ProducesResponseType(StatusCodes.Status204NoContent)]
    [ProducesResponseType(typeof(ValidationProblemDetails), StatusCodes.Status400BadRequest)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status404NotFound)]
    public async Task<IActionResult> Update(int id, CourseRequest request)
    {
        var course = await _context.Courses.FirstOrDefaultAsync(c => c.Id == id);

        if (course is null)
        {
            return CourseNotFound(id);
        }

        course.Title = request.Title.Trim();
        course.Description = request.Description.Trim();
        course.Category = request.Category.Trim();
        course.WorkloadHours = request.WorkloadHours;

        await _context.SaveChangesAsync();

        return NoContent();
    }

    [HttpDelete("{id:int}")]
    [Authorize(Roles = Roles.Admin)]
    [SwaggerOperation(Summary = "Remove um curso", Description = "Exige o papel Admin. Curso que ja tem matricula nao pode ser removido.")]
    [ProducesResponseType(StatusCodes.Status204NoContent)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status404NotFound)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status409Conflict)]
    public async Task<IActionResult> Delete(int id)
    {
        var course = await _context.Courses.FirstOrDefaultAsync(c => c.Id == id);

        if (course is null)
        {
            return CourseNotFound(id);
        }

        if (await _context.Enrollments.AnyAsync(enrollment => enrollment.CourseId == id))
        {
            return Problem(
                statusCode: StatusCodes.Status409Conflict,
                title: "Curso com matriculas",
                detail: "Nao da para remover um curso que ja tem matricula. Cancele as matriculas antes.");
        }

        _context.Courses.Remove(course);
        await _context.SaveChangesAsync();

        return NoContent();
    }

    private ObjectResult CourseNotFound(int id)
    {
        return Problem(
            statusCode: StatusCodes.Status404NotFound,
            title: "Curso nao encontrado",
            detail: $"Nao existe curso com o id {id}.");
    }
}
