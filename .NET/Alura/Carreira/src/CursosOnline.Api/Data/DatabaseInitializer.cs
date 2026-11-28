using CursosOnline.Api.Models;
using CursosOnline.Api.Security;
using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;

namespace CursosOnline.Api.Data;

public static class DatabaseInitializer
{
    public static async Task RunAsync(IServiceProvider services, bool applyMigrations)
    {
        using var scope = services.CreateScope();
        var provider = scope.ServiceProvider;
        var logger = provider.GetRequiredService<ILoggerFactory>().CreateLogger(nameof(DatabaseInitializer));

        if (applyMigrations)
        {
            await provider.GetRequiredService<AppDbContext>().Database.MigrateAsync();
        }

        var roleManager = provider.GetRequiredService<RoleManager<IdentityRole>>();

        foreach (var role in Roles.All)
        {
            if (await roleManager.RoleExistsAsync(role))
            {
                continue;
            }

            EnsureSucceeded(await roleManager.CreateAsync(new IdentityRole(role)), $"Falha ao criar o papel {role}");
            logger.LogInformation("Papel {Role} criado.", role);
        }

        var configuration = provider.GetRequiredService<IConfiguration>();
        var email = configuration["Seed:AdminEmail"];
        var password = configuration["Seed:AdminPassword"];

        if (string.IsNullOrWhiteSpace(email) || string.IsNullOrWhiteSpace(password))
        {
            logger.LogWarning("Seed do admin ignorado: Seed:AdminEmail ou Seed:AdminPassword nao configurados.");
            return;
        }

        var userManager = provider.GetRequiredService<UserManager<ApplicationUser>>();
        var admin = await userManager.FindByEmailAsync(email);

        if (admin is null)
        {
            admin = new ApplicationUser
            {
                UserName = email,
                Email = email,
                EmailConfirmed = true
            };

            EnsureSucceeded(await userManager.CreateAsync(admin, password), "Falha ao criar o usuario admin do seed");
            logger.LogInformation("Usuario admin {Email} criado.", email);
        }

        if (!await userManager.IsInRoleAsync(admin, Roles.Admin))
        {
            EnsureSucceeded(
                await userManager.AddToRoleAsync(admin, Roles.Admin),
                $"Falha ao colocar o admin no papel {Roles.Admin}");
        }
    }

    private static void EnsureSucceeded(IdentityResult result, string mensagem)
    {
        if (result.Succeeded)
        {
            return;
        }

        var errors = string.Join("; ", result.Errors.Select(e => e.Description));
        throw new InvalidOperationException($"{mensagem}: {errors}");
    }
}
