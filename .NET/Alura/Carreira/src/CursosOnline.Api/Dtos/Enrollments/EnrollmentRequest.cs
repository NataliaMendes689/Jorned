using System.ComponentModel.DataAnnotations;

namespace CursosOnline.Api.Dtos.Enrollments;

public class EnrollmentRequest
{
    [Range(1, int.MaxValue, ErrorMessage = "Informe um courseId valido.")]
    public int CourseId { get; set; }

    public int? StudentId { get; set; }
}
