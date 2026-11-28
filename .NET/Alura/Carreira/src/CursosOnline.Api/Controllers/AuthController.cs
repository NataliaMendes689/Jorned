using CursosOnline.Api.Data;
using CursosOnline.Api.Dtos.Auth;
using CursosOnline.Api.Models;
using CursosOnline.Api.Security;
using Microsoft.AspNetCore.Identity;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Swashbuckle.AspNetCore.Annotations;

namespace CursosOnline.Api.Controllers;

[ApiController]
[Route("api/auth")]
public class AuthController : ControllerBase
{
    private readonly UserManager<ApplicationUser> _userManager;
    private readonly SignInManager<ApplicationUser> _signInManager;
    private readonly TokenService _tokenService;
    private readonly AppDbContext _context;

    public AuthController(
        UserManager<ApplicationUser> userManager,
        SignInManager<ApplicationUser> signInManager,
        TokenService tokenService,
        AppDbContext context)
    {
        _userManager = userManager;
        _signInManager = signInManager;
        _tokenService = tokenService;
        _context = context;
    }

    [HttpPost("register")]
    [SwaggerOperation(Summary = "Registra um usuario novo", Description = "Publico. O usuario nasce no papel Student. O perfil de estudante e criado depois pelo Admin em POST /api/students.")]
    [ProducesResponseType(typeof(RegisteredUserResponse), StatusCodes.Status201Created)]
    [ProducesResponseType(typeof(ValidationProblemDetails), StatusCodes.Status400BadRequest)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status409Conflict)]
    public async Task<ActionResult<RegisteredUserResponse>> Register(RegisterRequest request)
    {
        var email = request.Email.Trim();

        if (await _userManager.FindByEmailAsync(email) is not null)
        {
            return Problem(
                statusCode: StatusCodes.Status409Conflict,
                title: "E-mail ja cadastrado",
                detail: "Ja existe um usuario com esse e-mail.");
        }

        var user = new ApplicationUser
        {
            UserName = email,
            Email = email
        };

        var created = await _userManager.CreateAsync(user, request.Password);

        if (!created.Succeeded)
        {
            foreach (var error in created.Errors)
            {
                ModelState.AddModelError(error.Code, error.Description);
            }

            return ValidationProblem(ModelState);
        }

        await _userManager.AddToRoleAsync(user, Roles.Student);

        var response = new RegisteredUserResponse
        {
            Id = user.Id,
            Email = email
        };

        return StatusCode(StatusCodes.Status201Created, response);
    }

    [HttpPost("login")]
    [SwaggerOperation(Summary = "Autentica e devolve o par de tokens", Description = "Publico. Tentativa errada conta para o lockout, que bloqueia por 15 minutos depois de 5 falhas.")]
    [ProducesResponseType(typeof(AuthResponse), StatusCodes.Status200OK)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status401Unauthorized)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status423Locked)]
    public async Task<ActionResult<AuthResponse>> Login(LoginRequest request)
    {
        var user = await _userManager.FindByEmailAsync(request.Email.Trim());

        if (user is null)
        {
            return InvalidCredentials();
        }

        var result = await _signInManager.CheckPasswordSignInAsync(user, request.Password, lockoutOnFailure: true);

        if (result.IsLockedOut)
        {
            return Problem(
                statusCode: StatusCodes.Status423Locked,
                title: "Conta bloqueada",
                detail: "A conta esta temporariamente bloqueada por excesso de tentativas.");
        }

        if (!result.Succeeded)
        {
            return InvalidCredentials();
        }

        return Ok(await BuildAuthResponseAsync(user));
    }

    [HttpPost("refresh")]
    [SwaggerOperation(Summary = "Troca o refresh token por um par novo", Description = "Publico, mas exige um refresh token valido. O token usado e revogado na troca.")]
    [ProducesResponseType(typeof(AuthResponse), StatusCodes.Status200OK)]
    [ProducesResponseType(typeof(ProblemDetails), StatusCodes.Status401Unauthorized)]
    public async Task<ActionResult<AuthResponse>> Refresh(RefreshRequest request)
    {
        var hash = TokenService.Hash(request.RefreshToken);
        var stored = await _context.RefreshTokens.FirstOrDefaultAsync(token => token.TokenHash == hash);

        if (stored is null || !stored.IsActive(DateTime.UtcNow))
        {
            return Problem(
                statusCode: StatusCodes.Status401Unauthorized,
                title: "Refresh token invalido",
                detail: "O refresh token nao existe, ja foi usado ou expirou.");
        }

        var user = await _userManager.FindByIdAsync(stored.UserId);

        if (user is null)
        {
            return Problem(
                statusCode: StatusCodes.Status401Unauthorized,
                title: "Refresh token invalido",
                detail: "O usuario do refresh token nao existe mais.");
        }

        stored.RevokedAt = DateTime.UtcNow;

        return Ok(await BuildAuthResponseAsync(user));
    }

    private async Task<AuthResponse> BuildAuthResponseAsync(ApplicationUser user)
    {
        var roles = await _userManager.GetRolesAsync(user);
        var (accessToken, expiresAt) = _tokenService.CreateAccessToken(user, roles);
        var refreshToken = _tokenService.CreateRefreshToken(user.Id, out var plainRefreshToken);

        _context.RefreshTokens.Add(refreshToken);
        await _context.SaveChangesAsync();

        return new AuthResponse
        {
            AccessToken = accessToken,
            ExpiresAt = expiresAt,
            RefreshToken = plainRefreshToken
        };
    }

    private ObjectResult InvalidCredentials()
    {
        return Problem(
            statusCode: StatusCodes.Status401Unauthorized,
            title: "Credenciais invalidas",
            detail: "E-mail ou senha incorretos.");
    }
}
