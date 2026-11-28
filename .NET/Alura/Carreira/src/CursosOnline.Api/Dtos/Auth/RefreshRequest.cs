using System.ComponentModel.DataAnnotations;

namespace CursosOnline.Api.Dtos.Auth;

public class RefreshRequest
{
    [Required(ErrorMessage = "O refresh token e obrigatorio.")]
    public string RefreshToken { get; set; } = string.Empty;
}
