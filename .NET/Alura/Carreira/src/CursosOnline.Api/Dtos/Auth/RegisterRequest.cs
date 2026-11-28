using System.ComponentModel.DataAnnotations;

namespace CursosOnline.Api.Dtos.Auth;

public class RegisterRequest
{
    [Required(ErrorMessage = "O e-mail e obrigatorio.")]
    [EmailAddress(ErrorMessage = "Informe um e-mail valido.")]
    [MaxLength(256)]
    public string Email { get; set; } = string.Empty;

    [Required(ErrorMessage = "A senha e obrigatoria.")]
    public string Password { get; set; } = string.Empty;
}
