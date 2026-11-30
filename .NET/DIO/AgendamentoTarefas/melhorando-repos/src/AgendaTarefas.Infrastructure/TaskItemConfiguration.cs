using AgendaTarefas.Domain;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace AgendaTarefas.Infrastructure;

/// <summary>Mapeamento da tabela Tarefas.</summary>
internal sealed class TaskItemConfiguration : IEntityTypeConfiguration<TaskItem>
{
    /// <summary>Collation sem diferenciar maiúsculas nem acentos usada na busca por título.</summary>
    public const string TitleCollation = "Latin1_General_100_CI_AI";

    public void Configure(EntityTypeBuilder<TaskItem> builder)
    {
        builder.ToTable("Tarefas");
        builder.HasKey(t => t.Id);
        builder.Property(t => t.Id).ValueGeneratedNever();
        builder.Property(t => t.Title).HasMaxLength(TaskItem.TitleMaxLength).IsRequired().UseCollation(TitleCollation);
        builder.Property(t => t.Description).HasMaxLength(TaskItem.DescriptionMaxLength);
        builder.Property(t => t.DueAt).IsRequired();
        builder.Property(t => t.Status).HasConversion<string>().HasMaxLength(16).IsRequired();
        builder.Property(t => t.CreatedAt).IsRequired();
        builder.Property(t => t.RowVersion).IsRowVersion();

        builder.HasIndex(t => t.DueAt);
        builder.HasIndex(t => new { t.Status, t.DueAt });
    }
}
