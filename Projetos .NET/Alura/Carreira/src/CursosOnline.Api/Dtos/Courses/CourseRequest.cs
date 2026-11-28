using System.ComponentModel.DataAnnotations;

namespace CursosOnline.Api.Dtos.Courses;

public class CourseRequest : IValidatableObject
{
    [Required(ErrorMessage = "O titulo e obrigatorio.")]
    [MaxLength(100)]
    public string Title { get; set; } = string.Empty;

    [Required(ErrorMessage = "A descricao e obrigatoria.")]
    [MaxLength(2000)]
    public string Description { get; set; } = string.Empty;

    [Required(ErrorMessage = "A categoria e obrigatoria.")]
    [MaxLength(50)]
    public string Category { get; set; } = string.Empty;

    [Range(1, 1000, ErrorMessage = "A carga horaria precisa ficar entre 1 e 1000 horas.")]
    public int WorkloadHours { get; set; }

    public IEnumerable<ValidationResult> Validate(ValidationContext validationContext)
    {
        if (Title.Trim().Length < 3)
        {
            yield return new ValidationResult(
                "O titulo precisa ter no minimo 3 caracteres.",
                new[] { nameof(Title) });
        }
    }
}
