using System.ComponentModel.DataAnnotations;

namespace CursosOnline.Api.Dtos.Students;

public class StudentCreateRequest : IValidatableObject
{
    [Required(ErrorMessage = "O userId do Identity e obrigatorio.")]
    public string UserId { get; set; } = string.Empty;

    [Required(ErrorMessage = "O nome completo e obrigatorio.")]
    [MaxLength(150)]
    public string FullName { get; set; } = string.Empty;

    [Required(ErrorMessage = "O e-mail e obrigatorio.")]
    [EmailAddress(ErrorMessage = "Informe um e-mail valido.")]
    [MaxLength(256)]
    public string Email { get; set; } = string.Empty;

    public IEnumerable<ValidationResult> Validate(ValidationContext validationContext)
    {
        if (FullName.Trim().Length < 3)
        {
            yield return new ValidationResult(
                "O nome completo precisa ter no minimo 3 caracteres.",
                new[] { nameof(FullName) });
        }
    }
}
