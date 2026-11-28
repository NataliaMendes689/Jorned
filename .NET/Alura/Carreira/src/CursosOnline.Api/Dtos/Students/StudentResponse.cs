using CursosOnline.Api.Models;

namespace CursosOnline.Api.Dtos.Students;

public class StudentResponse
{
    public int Id { get; set; }
    public string FullName { get; set; } = string.Empty;
    public string Email { get; set; } = string.Empty;
    public DateTime RegisteredAt { get; set; }
    public bool IsActive { get; set; }

    public static StudentResponse From(Student student)
    {
        return new StudentResponse
        {
            Id = student.Id,
            FullName = student.FullName,
            Email = student.Email,
            RegisteredAt = student.RegisteredAt,
            IsActive = student.IsActive
        };
    }
}
