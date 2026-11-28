namespace CursosOnline.Api.Security;

public static class Roles
{
    public const string Admin = "Admin";
    public const string Instructor = "Instructor";
    public const string Student = "Student";

    public static readonly string[] All = new[] { Admin, Instructor, Student };
}
