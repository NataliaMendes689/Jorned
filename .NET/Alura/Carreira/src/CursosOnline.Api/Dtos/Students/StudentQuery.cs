namespace CursosOnline.Api.Dtos.Students;

public class StudentQuery : PagedQuery
{
    public string? Search { get; set; }
    public bool? IsActive { get; set; }
}
