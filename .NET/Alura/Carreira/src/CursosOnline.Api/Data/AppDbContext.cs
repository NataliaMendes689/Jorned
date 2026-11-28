using CursosOnline.Api.Models;
using Microsoft.AspNetCore.Identity.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore;

namespace CursosOnline.Api.Data;

public class AppDbContext : IdentityDbContext<ApplicationUser>
{
    public AppDbContext(DbContextOptions<AppDbContext> options) : base(options)
    {
    }

    public DbSet<Course> Courses => Set<Course>();
    public DbSet<Student> Students => Set<Student>();
    public DbSet<Enrollment> Enrollments => Set<Enrollment>();
    public DbSet<RefreshToken> RefreshTokens => Set<RefreshToken>();

    protected override void ConfigureConventions(ModelConfigurationBuilder configurationBuilder)
    {
        configurationBuilder.Properties<DateTime>().HaveConversion<UtcDateTimeConverter>();
    }

    protected override void OnModelCreating(ModelBuilder builder)
    {
        base.OnModelCreating(builder);

        builder.Entity<ApplicationUser>()
            .HasIndex(u => u.NormalizedEmail)
            .IsUnique();

        builder.Entity<Course>(course =>
        {
            course.Property(c => c.Title).IsRequired().HasMaxLength(100);
            course.Property(c => c.Description).IsRequired().HasMaxLength(2000);
            course.Property(c => c.Category).IsRequired().HasMaxLength(50);

            course.HasIndex(c => c.Category);
            course.HasIndex(c => c.Title);
        });

        builder.Entity<Student>(student =>
        {
            student.Property(s => s.FullName).IsRequired().HasMaxLength(150);
            student.Property(s => s.Email).IsRequired().HasMaxLength(256);
            student.Property(s => s.UserId).IsRequired();

            student.HasIndex(s => s.Email).IsUnique();
            student.HasIndex(s => s.UserId).IsUnique();

            student.HasOne<ApplicationUser>()
                .WithOne()
                .HasForeignKey<Student>(s => s.UserId)
                .OnDelete(DeleteBehavior.Cascade);
        });

        builder.Entity<Enrollment>(enrollment =>
        {
            enrollment.HasIndex(e => new { e.StudentId, e.CourseId }).IsUnique();

            enrollment.HasOne(e => e.Student)
                .WithMany(s => s.Enrollments)
                .HasForeignKey(e => e.StudentId)
                .OnDelete(DeleteBehavior.Cascade);

            enrollment.HasOne(e => e.Course)
                .WithMany(c => c.Enrollments)
                .HasForeignKey(e => e.CourseId)
                .OnDelete(DeleteBehavior.Restrict);
        });

        builder.Entity<RefreshToken>(refreshToken =>
        {
            refreshToken.Property(t => t.UserId).IsRequired();
            refreshToken.Property(t => t.TokenHash).IsRequired().HasMaxLength(64);

            refreshToken.HasIndex(t => t.TokenHash).IsUnique();
            refreshToken.HasIndex(t => t.UserId);

            refreshToken.HasOne<ApplicationUser>()
                .WithMany()
                .HasForeignKey(t => t.UserId)
                .OnDelete(DeleteBehavior.Cascade);
        });
    }
}
