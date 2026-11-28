namespace ScreenSound.Modelos;

public class Musica
{
    public Musica()
    {
    }

    public Musica(string nome)
    {
        Nome = nome;
    }

    public int Id { get; set; }
    public string Nome { get; set; } = string.Empty;
    public int? AnoLancamento { get; set; }

    public int? ArtistaId { get; set; }
    public virtual Artista? Artista { get; set; }

    public virtual ICollection<Genero> Generos { get; set; } = new List<Genero>();

    public void ExibirFichaTecnica()
    {
        Console.WriteLine($"Nome: {Nome}");
        Console.WriteLine($"Artista: {Artista?.Nome}");
        Console.WriteLine($"Ano de lançamento: {AnoLancamento}");
    }

    public override string ToString()
    {
        return $"Id: {Id} | Nome: {Nome}";
    }
}
