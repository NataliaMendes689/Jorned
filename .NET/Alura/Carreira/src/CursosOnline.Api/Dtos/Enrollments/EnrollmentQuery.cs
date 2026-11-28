using CursosOnline.Api.Models;

namespace CursosOnline.Api.Dtos.Enrollments;

public class EnrollmentQuery : PagedQuery
{
    public EnrollmentStatus? Status { get; set; }
}
