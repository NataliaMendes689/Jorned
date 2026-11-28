using CursosOnline.Api.Data;
using CursosOnline.Api.Dtos;
using CursosOnline.Api.Dtos.Enrollments;
using CursosOnline.Api.Models;
using CursosOnline.Api.Security;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Swashbuckle.AspNetCore.Annotations;

namespace CursosOnline.Api.Controllers;

[ApiController]
[Authorize]
public class EnrollmentsController : ControllerBase
{
    private readonly AppDbContext _context;

    public EnrollmentsController(AppDbContext context)
    {
        _context = context;
    }

    [HttpPost("api/enrollments")]
    [SwaggerOperation(Summary = "Matricula um estudante em um curso", Description = "Qualquer usuario autenticado. O estudante se matricula sozinho e nao envia studentId. So o Admin informa studentId, e sem ele recebe 400. Rematricular em curso cancelado reativa a matricula e devolve 200.")]
    [ProducesResponseType(typeof(EnrollmentResponse), StatusCodes.Status201Created)]
    [ProducesResponseType(typeof(EnrollmentResponse), StatusCodes.Status200OK)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status400BadRequest)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status403Forbidden)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status404NotFound)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status409Conflict)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status422UnprocessableEntity)]
    public async Task<ActionResult<EnrollmentResponse>> Create(EnrollmentRequest request)
    {
        var (target, failure) = await ResolveStudentAsync(request.StudentId);

        if (failure is not null)
        {
            return failure;
        }

        var student = target!;

        if (!student.IsActive)
        {
            return Problem(
                statusCode: StatusCodes.Status422UnprocessableEntity,
                title: "Estudante inativo",
                detail: "Um estudante desativado nao pode se matricular.");
        }

        var course = await _context.Courses.FirstOrDefaultAsync(c => c.Id == request.CourseId);

        if (course is null)
        {
            return Problem(
                statusCode: StatusCodes.Status404NotFound,
                title: "Curso nao encontrado",
                detail: $"Nao existe curso com o id {request.CourseId}.");
        }

        var existing = await _context.Enrollments
            .Include(e => e.Course)
            .FirstOrDefaultAsync(e => e.StudentId == student.Id && e.CourseId == course.Id);

        if (existing is not null)
        {
            if (existing.Status == EnrollmentStatus.Active)
            {
                return AlreadyEnrolled();
            }

            existing.Status = EnrollmentStatus.Active;
            existing.EnrolledAt = DateTime.UtcNow;
            await _context.SaveChangesAsync();

            return Ok(EnrollmentResponse.From(existing));
        }

        var enrollment = new Enrollment
        {
            StudentId = student.Id,
            CourseId = course.Id,
            Status = EnrollmentStatus.Active,
            EnrolledAt = DateTime.UtcNow
        };

        _context.Enrollments.Add(enrollment);

        try
        {
            await _context.SaveChangesAsync();
        }
        catch (DbUpdateException)
        {
            return AlreadyEnrolled();
        }

        enrollment.Course = course;

        return CreatedAtAction(nameof(GetById), new { id = enrollment.Id }, EnrollmentResponse.From(enrollment));
    }

    [HttpGet("api/enrollments/{id:int}")]
    [SwaggerOperation(Summary = "Detalha uma matricula", Description = "Admin ou o dono da matricula.")]
    [ProducesResponseType(typeof(EnrollmentResponse), StatusCodes.Status200OK)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status403Forbidden)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status404NotFound)]
    public async Task<ActionResult<EnrollmentResponse>> GetById(int id)
    {
        var enrollment = await _context.Enrollments
            .AsNoTracking()
            .Include(e => e.Course)
            .Include(e => e.Student)
            .FirstOrDefaultAsync(e => e.Id == id);

        if (enrollment is null)
        {
            return EnrollmentNotFound(id);
        }

        if (!CanAccess(enrollment.Student))
        {
            return Forbidden();
        }

        return Ok(EnrollmentResponse.From(enrollment));
    }

    [HttpGet("api/students/{studentId:int}/enrollments")]
    [SwaggerOperation(Summary = "Lista as matriculas de um estudante", Description = "Admin ou o proprio estudante. Filtra por status: 1 ativa, 2 cancelada.")]
    [ProducesResponseType(typeof(PagedResult<EnrollmentResponse>), StatusCodes.Status200OK)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status403Forbidden)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status404NotFound)]
    public async Task<ActionResult<PagedResult<EnrollmentResponse>>> ListByStudent(
        int studentId,
        [FromQuery] EnrollmentQuery query)
    {
        var student = await _context.Students.AsNoTracking().FirstOrDefaultAsync(s => s.Id == studentId);

        if (student is null)
        {
            return Problem(
                statusCode: StatusCodes.Status404NotFound,
                title: "Estudante nao encontrado",
                detail: $"Nao existe estudante com o id {studentId}.");
        }

        if (!CanAccess(student))
        {
            return Forbidden();
        }

        var enrollments = _context.Enrollments
            .AsNoTracking()
            .Include(e => e.Course)
            .Where(e => e.StudentId == studentId);

        if (query.Status is not null)
        {
            enrollments = enrollments.Where(e => e.Status == query.Status);
        }

        var totalItems = await enrollments.CountAsync();

        var items = await enrollments
            .OrderByDescending(e => e.EnrolledAt)
            .Skip(query.Skip)
            .Take(query.PageSize)
            .ToListAsync();

        return Ok(new PagedResult<EnrollmentResponse>
        {
            Items = items.Select(EnrollmentResponse.From).ToList(),
            Page = query.Page,
            PageSize = query.PageSize,
            TotalItems = totalItems
        });
    }

    [HttpDelete("api/enrollments/{id:int}")]
    [SwaggerOperation(Summary = "Cancela uma matricula", Description = "Admin ou o dono. Muda o status para cancelada e mantem a linha, para o historico nao se perder.")]
    [ProducesResponseType(StatusCodes.Status204NoContent)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status403Forbidden)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status404NotFound)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status409Conflict)]
    public async Task<IActionResult> Cancel(int id)
    {
        var enrollment = await _context.Enrollments
            .Include(e => e.Student)
            .FirstOrDefaultAsync(e => e.Id == id);

        if (enrollment is null)
        {
            return EnrollmentNotFound(id);
        }

        if (!CanAccess(enrollment.Student))
        {
            return Forbidden();
        }

        if (enrollment.Status == EnrollmentStatus.Cancelled)
        {
            return Problem(
                statusCode: StatusCodes.Status409Conflict,
                title: "Matricula ja cancelada",
                detail: "Essa matricula ja esta cancelada.");
        }

        enrollment.Status = EnrollmentStatus.Cancelled;
        await _context.SaveChangesAsync();

        return NoContent();
    }

    private async Task<(Student? Student, ObjectResult? Failure)> ResolveStudentAsync(int? studentId)
    {
        if (User.IsAdmin())
        {
            if (studentId is null)
            {
                return (null, Problem(
                    statusCode: StatusCodes.Status400BadRequest,
                    title: "studentId obrigatorio",
                    detail: "Um admin precisa informar o studentId de quem vai ser matriculado."));
            }

            var student = await _context.Students.FirstOrDefaultAsync(s => s.Id == studentId);

            if (student is null)
            {
                return (null, Problem(
                    statusCode: StatusCodes.Status404NotFound,
                    title: "Estudante nao encontrado",
                    detail: $"Nao existe estudante com o id {studentId}."));
            }

            return (student, null);
        }

        var ownProfile = await _context.Students.FirstOrDefaultAsync(s => s.UserId == User.GetUserId());

        if (ownProfile is null)
        {
            return (null, Problem(
                statusCode: StatusCodes.Status404NotFound,
                title: "Perfil nao encontrado",
                detail: "O usuario autenticado ainda nao tem perfil de estudante."));
        }

        if (studentId is not null && studentId != ownProfile.Id)
        {
            return (null, Problem(
                statusCode: StatusCodes.Status403Forbidden,
                title: "Acesso negado",
                detail: "Voce so pode matricular a si mesmo."));
        }

        return (ownProfile, null);
    }

    private bool CanAccess(Student student)
    {
        return User.IsAdmin() || student.UserId == User.GetUserId();
    }

    private ObjectResult AlreadyEnrolled()
    {
        return Problem(
            statusCode: StatusCodes.Status409Conflict,
            title: "Matricula ja existe",
            detail: "Esse estudante ja esta matriculado nesse curso.");
    }

    private ObjectResult EnrollmentNotFound(int id)
    {
        return Problem(
            statusCode: StatusCodes.Status404NotFound,
            title: "Matricula nao encontrada",
            detail: $"Nao existe matricula com o id {id}.");
    }

    private ObjectResult Forbidden()
    {
        return Problem(
            statusCode: StatusCodes.Status403Forbidden,
            title: "Acesso negado",
            detail: "Voce so pode acessar as suas proprias matriculas.");
    }
}
