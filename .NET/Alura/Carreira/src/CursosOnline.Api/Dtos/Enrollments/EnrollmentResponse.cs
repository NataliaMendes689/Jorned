using CursosOnline.Api.Models;

namespace CursosOnline.Api.Dtos.Enrollments;

public class EnrollmentResponse
{
    public int Id { get; set; }
    public int StudentId { get; set; }
    public int CourseId { get; set; }
    public string CourseTitle { get; set; } = string.Empty;
    public string CourseCategory { get; set; } = string.Empty;
    public EnrollmentStatus Status { get; set; }
    public DateTime EnrolledAt { get; set; }

    public static EnrollmentResponse From(Enrollment enrollment)
    {
        return new EnrollmentResponse
        {
            Id = enrollment.Id,
            StudentId = enrollment.StudentId,
            CourseId = enrollment.CourseId,
            CourseTitle = enrollment.Course?.Title ?? string.Empty,
            CourseCategory = enrollment.Course?.Category ?? string.Empty,
            Status = enrollment.Status,
            EnrolledAt = enrollment.EnrolledAt
        };
    }
}
