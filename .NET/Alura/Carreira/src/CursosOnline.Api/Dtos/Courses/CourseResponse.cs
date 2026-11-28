using CursosOnline.Api.Models;

namespace CursosOnline.Api.Dtos.Courses;

public class CourseResponse
{
    public int Id { get; set; }
    public string Title { get; set; } = string.Empty;
    public string Description { get; set; } = string.Empty;
    public string Category { get; set; } = string.Empty;
    public int WorkloadHours { get; set; }
    public DateTime CreatedAt { get; set; }

    public static CourseResponse From(Course course)
    {
        return new CourseResponse
        {
            Id = course.Id,
            Title = course.Title,
            Description = course.Description,
            Category = course.Category,
            WorkloadHours = course.WorkloadHours,
            CreatedAt = course.CreatedAt
        };
    }
}
