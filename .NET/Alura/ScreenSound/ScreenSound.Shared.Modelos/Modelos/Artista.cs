namespace ScreenSound.Modelos;

public class Artista
{
    public virtual ICollection<Musica> Musicas { get; set; } = new List<Musica>();

    public Artista()
    {
    }

    public Artista(string nome, string bio)
    {
        Nome = nome;
        Bio = bio;
    }

    public int Id { get; set; }
    public string Nome { get; set; } = string.Empty;
    public string Bio { get; set; } = string.Empty;
    public string FotoPerfil { get; set; } = string.Empty;

    public void AdicionarMusica(Musica musica)
    {
        Musicas.Add(musica);
    }

    public void ExibirDiscografia()
    {
        Console.WriteLine($"Discografia do artista {Nome}");
        foreach (var musica in Musicas)
        {
            Console.WriteLine($"Música: {musica.Nome} - Ano de Lançamento: {musica.AnoLancamento}");
        }
    }

    public override string ToString()
    {
        return $"Id: {Id} | Nome: {Nome} | Bio: {Bio}";
    }
}
