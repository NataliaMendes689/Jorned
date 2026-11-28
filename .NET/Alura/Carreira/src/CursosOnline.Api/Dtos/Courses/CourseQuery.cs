namespace CursosOnline.Api.Dtos.Courses;

public class CourseQuery : PagedQuery
{
    public string? Category { get; set; }
    public string? Search { get; set; }
    public string? SortBy { get; set; }
    public bool Desc { get; set; }
}
